package com.uob.tap;

import com.uob.tap.Models.ChangeEnvelope;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ReportArchive {
 private final JdbcTemplate jdbc;
 private final RecordStore store;
 private final PdfReport pdf;
 private final Path directory;
 public record ReportInfo(long changeId, long savedVersion, String generatedAt, String filename,
                          boolean outdated, boolean available) {}
 public ReportArchive(JdbcTemplate jdbc, RecordStore store, PdfReport pdf,
                      @Value("${tap.reports.directory}") String directory) {
  this.jdbc=jdbc;this.store=store;this.pdf=pdf;this.directory=Path.of(directory).toAbsolutePath().normalize();
 }
 public List<ReportInfo> all() {
  return jdbc.query("SELECT a.*,c.revision FROM report_archive a JOIN change_record c ON c.id=a.change_id ORDER BY a.generated_at DESC",
   (r,n)->info(r.getLong("change_id"),r.getLong("saved_version"),r.getString("generated_at"),r.getString("filename"),r.getLong("revision")));
 }
 private ReportInfo info(long id,long version,String time,String filename,long current) {
  return new ReportInfo(id,version,time,filename,version!=current,Files.isRegularFile(resolve(filename)));
 }
 private Path resolve(String filename) {
  Path path=directory.resolve(filename).normalize();
  if(!path.getParent().equals(directory))throw new IllegalStateException("Invalid archived report path.");
  return path;
 }
 public synchronized byte[] generate(long id) {
  ChangeEnvelope record=store.get(id);
  try {
   byte[] bytes=pdf.generate(record);
   Files.createDirectories(directory);
   String filename="tap-change-"+id+"-r"+record.version()+"-"+UUID.randomUUID()+".pdf";
   Path target=resolve(filename);
   Path temporary=Files.createTempFile(directory,".report-",".tmp");
   boolean published=false;
   try {
    Files.write(temporary,bytes);
    Files.move(temporary,target,StandardCopyOption.ATOMIC_MOVE);
    try {
     jdbc.update("MERGE INTO report_archive(change_id,saved_version,generated_at,filename) KEY(change_id) VALUES(?,?,?,?)",
      id,record.version(),Instant.now().toString(),filename);
     published=true;
    } finally {
     if(!published)Files.deleteIfExists(target);
    }
   } finally { Files.deleteIfExists(temporary); }
   return bytes;
  } catch(IOException e) {
   throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"PDF could not be stored. Check the report folder permissions and free disk space.",e);
  }
 }
 public synchronized byte[] download(long id) {
  store.get(id);
  var names=jdbc.query("SELECT filename FROM report_archive WHERE change_id=?",(r,n)->r.getString(1),id);
  if(names.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"No stored PDF. Generate a PDF first.");
  try { return Files.readAllBytes(resolve(names.get(0))); }
  catch(NoSuchFileException e){throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Stored PDF is missing. Restore the report folder or generate a new PDF.");}
  catch(IOException e){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Stored PDF could not be read. Check report folder access.",e);}
 }
}
