package com.uob.tap;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uob.tap.Models.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.util.ArrayList;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:tap-test;DB_CLOSE_DELAY=-1","tap.reports.directory=${java.io.tmpdir}/tap-checklist-integration-reports"})
@AutoConfigureMockMvc
class ApplicationIntegrationTest {
 @Autowired MockMvc mvc;
 @Autowired ObjectMapper mapper;
 @Autowired RecordStore store;
 @Autowired ChangeService service;
 @Autowired PdfReport pdf;
 ChangeForm draft(){var f=new ChangeForm();f.ticketId="DEF-TEST";f.title="Shared profile validation";f.developer="Developer";return f;}
 ManifestItem manifest(){var m=new ManifestItem();m.componentId="example-shared-profile";m.name="EXAMPLE_SHARED_PROFILE";m.type="Profile";m.shared=true;m.version="v2";m.packageFile="exports/profile";m.description="Fix validation";m.packaged="Yes";m.packageEvidence="Object inventory matched";m.rollback="Restore backup v1";m.unitTestEvidence="UT-01 passed";return m;}
 @Test void draftPersistsWithAuditAndRejectsStaleWrites()throws Exception{
  var result=mvc.perform(post("/api/changes").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(new SaveRequest(draft(),0)))).andExpect(status().isCreated()).andReturn();
  JsonNode record=mapper.readTree(result.getResponse().getContentAsString());long id=record.get("id").asLong();
  mvc.perform(put("/api/changes/"+id).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(new SaveRequest(draft(),1)))).andExpect(status().isOk()).andExpect(jsonPath("$.version").value(2));
  mvc.perform(put("/api/changes/"+id).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(new SaveRequest(draft(),1)))).andExpect(status().isConflict());
  assertThat(store.history(id)).hasSize(2);
 }
 @Test void sharedComponentSuggestsEveryConsumer()throws Exception{
  mvc.perform(post("/api/impact-preview").contentType(MediaType.APPLICATION_JSON).content("{\"componentIds\":[\"example-shared-profile\"]}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.impacts.length()").value(3))
   .andExpect(jsonPath("$.impacts[0].instrument").value("Bonds"));
 }
 @Test void finalRequiresCoverageAndEvidence(){
  var form=draft();form.status="FINAL";form.catalogueRevision=store.configuration().revision();
  assertThatThrownBy(()->service.validateChange(form)).hasMessageContaining("at least one component");
 }
 @Test void completeFinalValidatesButMissingConsumerAndMismatchedTargetFail(){
  var form=complete();assertThatCode(()->service.validateChange(form)).doesNotThrowAnyException();
  var removed=form.impacts.remove(0);assertThatThrownBy(()->service.validateChange(form)).hasMessageContaining("Missing consumer");
  form.impacts.add(removed);form.deployments.get(0).actualVersion="v1";
  assertThatThrownBy(()->service.validateChange(form)).hasMessageContaining("matched deployment");
 }
 @Test void failedHistoricalAttemptCanBeFollowedByVerifiedAttempt(){
  var form=complete();var failed=new Deployment();failed.environment="SIT";failed.componentId="example-shared-profile";failed.status="Failed";
  form.deployments.add(0,failed);assertThatCode(()->service.validateChange(form)).doesNotThrowAnyException();
 }
 @Test void configurationConflictsDoNotOverwriteMappings(){
  var config=store.configuration();
  assertThatThrownBy(()->store.saveConfiguration(new ConfigEnvelope(config.revision()+100,config.data()))).hasMessageContaining("Configuration changed");
  assertThat(store.configuration().revision()).isEqualTo(config.revision());
 }
 @Test void pdfSpansPagesAndPreservesLastFields()throws Exception{
  var form=draft();form.summary="A long description with accented name José and a smart dash —. ".repeat(700);form.releaseSignoff="FINAL-FIELD-MARKER";
  var record=store.create(form);byte[] bytes=pdf.generate(record);
  try(var document=Loader.loadPDF(bytes)){
   assertThat(document.getNumberOfPages()).isGreaterThan(2);
   var text=new PDFTextStripper().getText(document);
   assertThat(text).contains("José","FINAL-FIELD-MARKER","DRAFT","Page 1 of");
   for(int n=1;n<=document.getNumberOfPages();n++){var stripper=new PDFTextStripper();stripper.setStartPage(n);stripper.setEndPage(n);assertThat(stripper.getText(document)).contains("TAP DEPLOYMENT CHECKLIST / DRAFT");}
  }
 }
 @Test void pdfEndpointDownloadsSavedRevision()throws Exception{
  long id=store.create(draft()).id();
  mvc.perform(get("/api/changes/"+id+"/report")).andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF))
   .andExpect(header().string("Content-Disposition","attachment; filename=\"tap-change-"+id+"-r1.pdf\""));
 }
 @Test void browserGuardAndInputValidation()throws Exception{
  mvc.perform(post("/api/changes").header("Origin","https://unrelated.example").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
  mvc.perform(post("/api/changes").contentType(MediaType.APPLICATION_JSON).content("{\"data\":{\"ticketId\":\"\",\"title\":\"\",\"developer\":\"\"},\"version\":0}")).andExpect(status().isBadRequest());
  mvc.perform(post("/api/changes").contentType(MediaType.APPLICATION_JSON).content("{\"data\":{\"ticketId\":\"T\",\"title\":\"T\",\"developer\":\"D\",\"manifest\":[null]},\"version\":0}")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/changes/999999999")).andExpect(status().isNotFound());
 }
 @Test void renderRepresentativeFinalReport()throws Exception{
  var record=store.create(complete());byte[] bytes=pdf.generate(record);
  var directory=java.nio.file.Path.of("target","report-preview");java.nio.file.Files.createDirectories(directory);
  java.nio.file.Files.write(directory.resolve("sample-final.pdf"),bytes);
  try(var document=Loader.loadPDF(bytes)){
   var renderer=new org.apache.pdfbox.rendering.PDFRenderer(document);
   for(int n=0;n<document.getNumberOfPages();n++)javax.imageio.ImageIO.write(renderer.renderImageWithDPI(n,100),"PNG",directory.resolve("page-"+(n+1)+".png").toFile());
  }
 }

 @Test void longTableEvidenceIsNotTruncatedAndStaysInsidePage() throws Exception {
  var form=complete();
  form.manifest.get(0).packageEvidence="Package evidence with a long object path /exports/shared/profile/validation. ".repeat(800)+" LONG-EVIDENCE-END";
  form.releaseSignoff="END-OF-REPORT-ATTESTATION";
  byte[] bytes=pdf.generate(store.create(form));
  try(var document=Loader.loadPDF(bytes)){
   var text=new PDFTextStripper().getText(document);
   assertThat(text).contains("LONG-EVIDENCE-END","END-OF-REPORT-ATTESTATION");
   var bounds=new PDFTextStripper(){
    @Override protected void processTextPosition(org.apache.pdfbox.text.TextPosition position){
     assertThat(position.getXDirAdj()).isGreaterThanOrEqualTo(39);
     assertThat(position.getXDirAdj()+position.getWidthDirAdj()).isLessThanOrEqualTo(556);
     assertThat(position.getYDirAdj()).isBetween(15f,825f);
     super.processTextPosition(position);
    }
   };
   bounds.getText(document);
  }
 }

 @Test @org.springframework.transaction.annotation.Transactional
 void supportsHundredsOfConsumersPerComponent() throws Exception {
  var current=store.configuration();
  var configuration=mapper.readValue(mapper.writeValueAsString(current.data()),Configuration.class);
  var component=configuration.components.get(0);component.consumers.clear();
  for(int n=0;n<250;n++){
   var consumer=new Consumer();consumer.instrument=configuration.instruments.get(0);consumer.module=configuration.modules.get(0);
   consumer.flow="Scale flow "+n;consumer.evidence="Dependency reference "+n;component.consumers.add(consumer);
  }
  mvc.perform(put("/api/configuration").contentType(MediaType.APPLICATION_JSON)
   .content(mapper.writeValueAsString(new ConfigEnvelope(current.revision(),configuration))))
   .andExpect(status().isOk()).andExpect(jsonPath("$.data.components[0].consumers.length()").value(250));
  mvc.perform(post("/api/impact-preview").contentType(MediaType.APPLICATION_JSON)
   .content("{\"componentIds\":[\"example-shared-profile\"]}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.impacts.length()").value(250));
 }
 private ChangeForm complete(){
  var form=draft();form.status="FINAL";form.catalogueRevision=store.configuration().revision();
  form.summary="Bond validation problem";form.expectedBehavior="Valid orders pass";form.qaOwner="QA";form.reviewer="Reviewer";
  form.releaseId="PKG-1";form.primaryInstrument="Bonds";form.riskReason="Shared profile affects three instruments";form.manifest.add(manifest());
  form.impacts=new ArrayList<>(service.preview(java.util.List.of("example-shared-profile")).impacts());
  for(var impact:form.impacts){impact.result="Passed";impact.testIds="REG-01";impact.owner="QA";impact.evidence="Test log";}
  ChangeService.CHECKS.forEach((id,label)->{var c=new Check();c.id=id;c.label=label;c.result="Yes";c.evidence="Reviewed evidence";form.checks.add(c);});
  var d=new Deployment();d.environment="SIT";d.componentId="example-shared-profile";d.expectedVersion="v2";d.actualVersion="v2";d.status="Matched";
  d.verifier="Deployer";d.verifiedAt="2026-12-21T14:30:00+08:00";d.evidence="Target export diff";d.packageRevision="PKG-1";d.attemptId="DEP-1";d.backupReference="backup-1";d.postDeployment="Smoke passed";form.deployments.add(d);
  form.developmentSignoff="Developer / date";form.packagingSignoff="Reviewer / date";form.qaSignoff="QA / date";form.releaseSignoff="Release / date";return form;
 }
}
