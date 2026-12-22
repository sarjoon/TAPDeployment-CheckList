package com.uob.tap;
import com.uob.tap.Models.*;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {
 private final RecordStore store;private final ChangeService service;private final PdfReport pdf;private final ReportArchive archive;
 public ApiController(RecordStore store,ChangeService service,PdfReport pdf,ReportArchive archive){this.store=store;this.service=service;this.pdf=pdf;this.archive=archive;}
 @GetMapping("/health") public Map<String,String> health(){return Map.of("status","UP");}
 @GetMapping("/configuration") public ConfigEnvelope configuration(){return store.configuration();}
 @PutMapping("/configuration") public ConfigEnvelope configuration(@RequestBody @Valid ConfigEnvelope request){
  service.validateConfiguration(request.data());return store.saveConfiguration(request);
 }
 @GetMapping("/checklist") public Map<String,String> checklist(){return ChangeService.CHECKS;}
 @GetMapping("/changes") public List<ChangeEnvelope> all(){return store.all();}
 @GetMapping("/changes/{id}") public ChangeEnvelope get(@PathVariable long id){return store.get(id);}
 @PostMapping("/changes") @ResponseStatus(HttpStatus.CREATED)
 public ChangeEnvelope create(@RequestBody @Valid SaveRequest request){service.validateChange(request.data());return store.create(request.data());}
 @PutMapping("/changes/{id}") public ChangeEnvelope update(@PathVariable long id,@RequestBody @Valid SaveRequest request){
  service.validateChange(request.data());return store.update(id,request);
 }
 @GetMapping("/changes/{id}/audit") public List<AuditEntry> history(@PathVariable long id){return store.history(id);}
 @PostMapping("/impact-preview") public ImpactPreview preview(@RequestBody @Valid ImpactRequest request){return service.preview(request.componentIds());}
 @GetMapping("/changes/{id}/report") public ResponseEntity<byte[]> report(@PathVariable long id)throws IOException{
  var record=store.get(id);
  return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
   .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"tap-change-"+id+"-r"+record.version()+".pdf\"")
   .header(HttpHeaders.CACHE_CONTROL,"no-store").body(archive.generate(id));
 }
 @GetMapping("/reports") public List<ReportArchive.ReportInfo> reports(){return archive.all();}
 @PostMapping("/changes/{id}/report") public ResponseEntity<byte[]> generateReport(@PathVariable long id)throws IOException{return report(id);}
 @GetMapping("/changes/{id}/report/download") public ResponseEntity<byte[]> storedReport(@PathVariable long id){
  return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
   .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"tap-change-"+id+".pdf\"")
   .header(HttpHeaders.CACHE_CONTROL,"no-store").body(archive.download(id));
 }
}
