package com.uob.tap;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uob.tap.Models.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;

@Repository
public class RecordStore {
 private final JdbcTemplate jdbc;
 private final ObjectMapper mapper;
 public RecordStore(JdbcTemplate jdbc, ObjectMapper mapper) { this.jdbc=jdbc; this.mapper=mapper; }
 public String json(Object value) {
  try { return mapper.writeValueAsString(value); } catch(JsonProcessingException e) { throw new IllegalStateException(e); }
 }
 public <T> T parse(String value, Class<T> type) {
  try { return mapper.readValue(value, type); } catch(JsonProcessingException e) { throw new IllegalStateException(e); }
 }
 public ConfigEnvelope configuration() {
  return jdbc.query("SELECT revision,payload FROM app_configuration WHERE id=1",
   (r,n)->new ConfigEnvelope(r.getLong(1), parse(r.getString(2), Configuration.class))).stream()
   .findFirst().orElseThrow(()->new IllegalStateException("Configuration not initialized"));
 }
 @Transactional
 public ConfigEnvelope saveConfiguration(ConfigEnvelope request) {
  int updated=jdbc.update("UPDATE app_configuration SET revision=revision+1,payload=? WHERE id=1 AND revision=?",
   json(request.data()),request.revision());
  if(updated!=1) throw new ResponseStatusException(HttpStatus.CONFLICT,"Configuration changed. Reload before saving.");
  return configuration();
 }
 public List<ChangeEnvelope> all() {
  return jdbc.query("SELECT * FROM change_record ORDER BY updated_at DESC,id DESC",
   (r,n)->new ChangeEnvelope(r.getLong("id"),r.getLong("revision"),r.getString("created_at"),
     r.getString("updated_at"),parse(r.getString("payload"),ChangeForm.class)));
 }
 public ChangeEnvelope get(long id) {
  return jdbc.query("SELECT * FROM change_record WHERE id=?", (r,n)->new ChangeEnvelope(r.getLong("id"),
   r.getLong("revision"),r.getString("created_at"),r.getString("updated_at"),parse(r.getString("payload"),ChangeForm.class)),id)
   .stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Change record not found."));
 }
 @Transactional
 public ChangeEnvelope create(ChangeForm data) {
  String now=Instant.now().toString(); String payload=json(data); var key=new GeneratedKeyHolder();
  jdbc.update(c->{var s=c.prepareStatement("INSERT INTO change_record(revision,created_at,updated_at,payload) VALUES(1,?,?,?)",Statement.RETURN_GENERATED_KEYS);
   s.setString(1,now);s.setString(2,now);s.setString(3,payload);return s;},key);
  long id=key.getKey().longValue(); audit(id,1,now,data); return get(id);
 }
 @Transactional
 public ChangeEnvelope update(long id, SaveRequest request) {
  get(id); String now=Instant.now().toString();
  int updated=jdbc.update("UPDATE change_record SET revision=revision+1,updated_at=?,payload=? WHERE id=? AND revision=?",
   now,json(request.data()),id,request.version());
  if(updated!=1) throw new ResponseStatusException(HttpStatus.CONFLICT,"This record changed. Reload before saving.");
  audit(id,request.version()+1,now,request.data()); return get(id);
 }
 private void audit(long id,long revision,String time,ChangeForm data) {
  jdbc.update("INSERT INTO change_audit(change_id,revision,recorded_at,actor,payload) VALUES(?,?,?,?,?)",
   id,revision,time,data.developer,json(data));
 }
 public List<AuditEntry> history(long id) {
  get(id); return jdbc.query("SELECT revision,recorded_at,actor FROM change_audit WHERE change_id=? ORDER BY revision DESC",
   (r,n)->new AuditEntry(r.getLong(1),r.getString(2),r.getString(3)),id);
 }
}
