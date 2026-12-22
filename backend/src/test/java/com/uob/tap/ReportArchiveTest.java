package com.uob.tap;

import com.uob.tap.Models.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import java.nio.file.*;
import java.util.Arrays;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:archive-test;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
class ReportArchiveTest {
 static final Path directory=temporaryDirectory();
 static Path temporaryDirectory(){try{return Files.createTempDirectory("tap-archive-test-");}catch(Exception e){throw new IllegalStateException(e);}}
 @DynamicPropertySource static void paths(DynamicPropertyRegistry registry){registry.add("tap.reports.directory",()->directory.toString());}
 @Autowired RecordStore store;
 @Autowired ReportArchive archive;
 @Autowired PdfReport pdf;
 @Autowired JdbcTemplate jdbc;
 @Autowired MockMvc mvc;
 ChangeEnvelope create(){var form=new ChangeForm();form.ticketId="ARCHIVE-1";form.title="Archive test";form.developer="Developer";return store.create(form);}

 @Test void preservesExactBytesAcrossServiceRestartAndOnlyListsLatestPdf()throws Exception{
  var record=create();
  byte[] first=archive.generate(record.id());
  assertThat(first).startsWith("%PDF".getBytes());
  assertThat(archive.download(record.id())).isEqualTo(first);
  var reloaded=new ReportArchive(jdbc,store,pdf,directory.toString());
  assertThat(reloaded.download(record.id())).isEqualTo(first);
  var changed=record.data();changed.title="Updated checklist";
  store.update(record.id(),new SaveRequest(changed,record.version()));
  assertThat(reloaded.all().stream().filter(r->r.changeId()==record.id()).findFirst().orElseThrow().outdated()).isTrue();
  assertThat(reloaded.download(record.id())).isEqualTo(first);
  byte[] latest=reloaded.generate(record.id());
  assertThat(Arrays.equals(first,latest)).isFalse();
  var rows=reloaded.all().stream().filter(r->r.changeId()==record.id()).toList();
  assertThat(rows).hasSize(1);
  assertThat(rows.get(0).savedVersion()).isEqualTo(2);
  assertThat(rows.get(0).outdated()).isFalse();
  assertThat(rows.get(0).available()).isTrue();
  assertThat(store.all().stream().filter(r->r.id()==record.id()).toList()).hasSize(1);
 }
 @Test void reportsMissingFilesAndCanRegenerate()throws Exception{
  var record=create();archive.generate(record.id());
  var info=archive.all().stream().filter(r->r.changeId()==record.id()).findFirst().orElseThrow();
  Files.delete(directory.resolve(info.filename()));
  mvc.perform(get("/api/changes/"+record.id()+"/report/download")).andExpect(status().isNotFound());
  assertThat(archive.all().stream().filter(r->r.changeId()==record.id()).findFirst().orElseThrow().available()).isFalse();
  mvc.perform(post("/api/changes/"+record.id()+"/report")).andExpect(status().isOk()).andExpect(content().contentType("application/pdf"));
  mvc.perform(get("/api/changes/"+record.id()+"/report/download")).andExpect(status().isOk());
 }
 @Test void storageFailureDoesNotPublishArchiveMetadata()throws Exception{
  var record=create();
  Path blocked=Files.createTempFile(directory,"not-a-folder-",".tmp");
  var broken=new ReportArchive(jdbc,store,pdf,blocked.toString());
  assertThatThrownBy(()->broken.generate(record.id())).hasMessageContaining("PDF could not be stored");
  assertThat(archive.all().stream().anyMatch(r->r.changeId()==record.id())).isFalse();
 }
 @Test void missingReportReturnsNotFound()throws Exception{
  var record=create();
  mvc.perform(get("/api/changes/"+record.id()+"/report/download")).andExpect(status().isNotFound());
 }
}
