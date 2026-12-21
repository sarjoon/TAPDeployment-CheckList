package com.uob.tap;
import com.uob.tap.Models.*;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ChangeService {
 public static final Map<String,String> CHECKS;
 static {
  var checks=new LinkedHashMap<String,String>();
  checks.put("impact","Direct and indirect consumers reviewed; unknown dependencies addressed");
  checks.put("qa-scope","QA agreed cross-instrument regression scope and exclusions");
  checks.put("inventory","Package inventory reconciled: no missing or unexplained extra objects");
  checks.put("merge","Overlapping tickets merged into one approved component version");
  checks.put("prior-fixes","Earlier fixes and prerequisite versions preserved");
  checks.put("package","Frozen package revision compared with approved exports");
  checks.put("rollback","Backup, rollback, environment parameters and deployment order reviewed");
  checks.put("target","Every target component verified after deployment");
  checks.put("smoke","Post-deployment actions and smoke tests completed");
  CHECKS=Collections.unmodifiableMap(checks);
 }
 private final RecordStore store;
 public ChangeService(RecordStore store){this.store=store;}
 public void validateConfiguration(Configuration c) {
  unique(c.instruments,"instrument");unique(c.modules,"module");unique(c.componentTypes,"component type");unique(c.environments,"environment");
  unique(c.components.stream().map(x->x.id).toList(),"component ID");
  for(var component:c.components){
   require(c.modules.contains(component.module),"Unknown component module: "+component.module);
   require(c.componentTypes.contains(component.type),"Unknown component type: "+component.type);
   for(var consumer:component.consumers){
    require(c.instruments.contains(consumer.instrument),"Unknown consumer instrument: "+consumer.instrument);
    require(c.modules.contains(consumer.module),"Unknown consumer module: "+consumer.module);
   }
   unique(component.consumers.stream().map(x->x.instrument+" / "+x.module+" / "+x.flow).toList(),"consumer");
  }
 }
 private void unique(List<String> values,String label){
  require(values.stream().map(x->x.trim().toLowerCase(Locale.ROOT)).distinct().count()==values.size(),"Duplicate "+label);
  require(values.stream().allMatch(x->x.equals(x.trim())),"Remove leading or trailing spaces from "+label);
 }
 public ImpactPreview preview(List<String> ids){
  var config=store.configuration();var impacts=new ArrayList<Impact>();
  for(String id:new LinkedHashSet<>(ids)){
   var component=config.data().components.stream().filter(x->x.id.equals(id)).findFirst()
    .orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unknown component: "+id));
   for(var consumer:component.consumers){
    var impact=new Impact();impact.componentId=id;impact.instrument=consumer.instrument;impact.module=consumer.module;
    impact.flow=consumer.flow;impact.reason=(component.shared?"Shared component consumer. ":"Component consumer. ")+consumer.evidence;
    impact.testIds=consumer.testIds;impacts.add(impact);
   }
  }
  return new ImpactPreview(config.revision(),impacts);
 }
 public void validateChange(ChangeForm f){
  unique(f.manifest.stream().map(x->x.componentId).toList(),"manifest component");
  Set<String> ids=f.manifest.stream().map(x->x.componentId).collect(Collectors.toSet());
  require(f.impacts.stream().allMatch(x->ids.contains(x.componentId)),"Impact references a component absent from the manifest.");
  require(f.deployments.stream().allMatch(x->ids.contains(x.componentId)),"Deployment references a component absent from the manifest.");
  unique(f.checks.stream().map(x->x.id).toList(),"checklist item");
  for(var check:f.checks){
   require(CHECKS.containsKey(check.id),"Unknown checklist item");
   check.label=CHECKS.get(check.id);
  }
  if(!"FINAL".equals(f.status))return;
  var config=store.configuration();
  require(f.catalogueRevision==config.revision(),"Configuration changed. Refresh impact suggestions and review scope before finalising.");
  require(!f.manifest.isEmpty(),"Add at least one component.");
  require(!f.summary.isBlank()&&!f.expectedBehavior.isBlank(),"Describe the problem and expected behaviour.");
  require(!f.qaOwner.isBlank()&&!f.reviewer.isBlank()&&!f.releaseId.isBlank(),"Complete QA owner, reviewer and release / package ID.");
  require(config.data().instruments.contains(f.primaryInstrument),"Select a configured primary instrument.");
  require(!f.riskReason.isBlank(),"Explain the risk rating.");
  for(var m:f.manifest){
   require(!m.version.isBlank()&&!m.packageFile.isBlank()&&!m.description.isBlank(),"Complete component change, package path and expected version for "+m.name);
   require("Yes".equals(m.packaged)||("Dependency".equals(m.action)&&"N/A".equals(m.packaged)&&!m.packageEvidence.isBlank()),"Confirm package inclusion or evidenced unchanged prerequisite for "+m.name);
   require(!m.packageEvidence.isBlank()&&!m.rollback.isBlank()&&!m.unitTestEvidence.isBlank(),"Add packaging, rollback and unit-test evidence for "+m.name);
  }
  var suggested=preview(f.manifest.stream().map(x->x.componentId).toList());
  for(var candidate:suggested.impacts()){
   require(f.impacts.stream().anyMatch(x->sameImpact(x,candidate)),"Missing consumer regression assessment: "+candidate.instrument+" / "+candidate.flow);
  }
  require(!f.impacts.isEmpty(),"Record regression scope, including the primary business flow.");
  require(f.impacts.stream().anyMatch(x->x.instrument.equals(f.primaryInstrument)&&x.required),"Add required regression coverage for the primary instrument.");
  for(var m:f.manifest)require(f.impacts.stream().anyMatch(x->x.componentId.equals(m.componentId)),"Record impact assessment for "+m.name);
  for(var i:f.impacts){
   if(i.required)require("Passed".equals(i.result)&&!i.testIds.isBlank()&&!i.owner.isBlank()&&!i.evidence.isBlank(),"Required regression must pass with test IDs, owner and evidence.");
   else require("Excluded".equals(i.result)&&!i.exclusion.isBlank()&&!i.owner.isBlank(),"Excluded regression needs a reason and named QA approver.");
  }
  for(var entry:CHECKS.entrySet()){
   var check=f.checks.stream().filter(x->x.id.equals(entry.getKey())).findFirst().orElse(null);
   require(check!=null&&("Yes".equals(check.result)||"N/A".equals(check.result))&&!check.evidence.isBlank(),"Complete checklist with evidence: "+entry.getValue());
  }
  require(!f.deployments.isEmpty(),"Add a verified deployment environment.");
  var latestDeployments=new LinkedHashMap<String,Deployment>();
  for(var d:f.deployments)latestDeployments.put(d.environment+" / "+d.componentId,d);
  for(var d:latestDeployments.values()){
   require(config.data().environments.contains(d.environment),"Unknown deployment environment.");
   require("Matched".equals(d.status)&&!d.actualVersion.isBlank()&&!d.expectedVersion.isBlank()
    &&d.expectedVersion.equals(d.actualVersion)&&!d.verifier.isBlank()&&!d.verifiedAt.isBlank()
    &&!d.evidence.isBlank()&&!d.packageRevision.isBlank()&&!d.attemptId.isBlank()
    &&!d.backupReference.isBlank()&&!d.postDeployment.isBlank(),"Complete matched deployment evidence for "+d.environment+" / "+d.componentId);
   var manifest=f.manifest.stream().filter(x->x.componentId.equals(d.componentId)).findFirst().orElseThrow();
   require(manifest.version.equals(d.expectedVersion),"Deployment expected version differs from manifest.");
  }
  for(String environment:f.deployments.stream().map(x->x.environment).distinct().toList())
   for(String id:ids)require(f.deployments.stream().anyMatch(x->x.environment.equals(environment)&&x.componentId.equals(id)),"Missing component verification in "+environment);
  require(!f.developmentSignoff.isBlank()&&!f.packagingSignoff.isBlank()&&!f.qaSignoff.isBlank()&&!f.releaseSignoff.isBlank(),"Complete all four sign-offs, including names and dates.");
 }
 private boolean sameImpact(Impact a,Impact b){return a.componentId.equals(b.componentId)&&a.instrument.equals(b.instrument)&&a.module.equals(b.module)&&a.flow.equals(b.flow);}
 private void require(boolean condition,String message){if(!condition)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
}
