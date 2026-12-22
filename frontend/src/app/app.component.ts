import { Component, OnInit, signal, computed, HostListener } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { StoredReport, ChangeEnvelope, ChangeForm, ConfigEnvelope, Configuration, Deployment, Impact, ManifestItem, blankForm } from './models';

import { PackagingManagerComponent } from './packaging-manager.component';
import { DeploymentManagerComponent } from './deployment-manager.component';
import { CatalogueManagerComponent } from './catalogue-manager.component';
import { ManifestManagerComponent } from './manifest-manager.component';
import { ImpactManagerComponent } from './impact-manager.component';

@Component({selector:'tap-app',standalone:true,imports:[CommonModule,FormsModule,CatalogueManagerComponent,ManifestManagerComponent,ImpactManagerComponent,PackagingManagerComponent,DeploymentManagerComponent],templateUrl:'./app.component.html'})
export class AppComponent implements OnInit {
 readonly page=signal<'records'|'editor'|'configuration'>('records');
 readonly records=signal<ChangeEnvelope[]>([]);readonly reports=signal<StoredReport[]>([]);
 readonly config=signal<ConfigEnvelope|null>(null);
 readonly busy=signal(false);readonly error=signal('');readonly notice=signal('');
 readonly search=signal('');readonly stage=signal(0);
 readonly draftCount=computed(()=>this.records().filter(r=>r.data.status==='DRAFT').length);
 readonly filtered=computed(()=>this.records().filter(r=>(r.data.ticketId+' '+r.data.title+' '+r.data.releaseId).toLowerCase().includes(this.search().toLowerCase())));
 readonly stages=['Change details','Components','Impact & testing','Packaging','Environments','Sign-offs'];
 form:ChangeForm=blankForm();editingId:number|null=null;version=0;
 configDraft:Configuration={instruments:[],modules:[],componentTypes:[],environments:[],components:[]};
 configVersion=0;configText={instruments:'',modules:'',componentTypes:'',environments:''};
 selectedEnvironment='';checks:Record<string,string>={};
 dirty=false;configDirty=false;catalogueEditing=false;workspaceEditing=false;
 async ngOnInit(){await this.load();}
 @HostListener('window:beforeunload',['$event']) unload(event:BeforeUnloadEvent){if(this.dirty||this.configDirty||this.catalogueEditing||this.workspaceEditing)event.preventDefault();}
 async api<T>(path:string,options:RequestInit={}):Promise<T>{
  const response=await fetch('/api'+path,{...options,headers:{'Content-Type':'application/json',...options.headers}});
  if(!response.ok){const payload=await response.json().catch(()=>({detail:response.statusText}));throw new Error(payload.detail||'Request failed');}
  return response.json() as Promise<T>;
 }
 async action(work:()=>Promise<void>){this.busy.set(true);this.error.set('');this.notice.set('');try{await work();}catch(e){this.error.set(e instanceof Error?e.message:'Operation failed');}finally{this.busy.set(false);}}
 async load(){await this.action(async()=>{const [config,records,checks,reports]=await Promise.all([this.api<ConfigEnvelope>('/configuration'),this.api<ChangeEnvelope[]>('/changes'),this.api<Record<string,string>>('/checklist'),this.api<StoredReport[]>('/reports')]);this.config.set(config);this.records.set(records);this.checks=checks;this.reports.set(reports);});}
 confirmLeave(){return !(this.dirty||this.configDirty||this.catalogueEditing||this.workspaceEditing)||window.confirm('Discard unsaved changes?');}
 async navigate(page:'records'|'configuration'){if(!this.confirmLeave())return;this.dirty=false;this.configDirty=false;this.catalogueEditing=false;this.workspaceEditing=false;this.error.set('');this.notice.set('');if(page==='configuration'){await this.action(async()=>{const c=await this.api<ConfigEnvelope>('/configuration');this.config.set(c);this.configDraft=structuredClone(c.data);this.configVersion=c.revision;for(const key of ['instruments','modules','componentTypes','environments'] as const)this.configText[key]=this.configDraft[key].join('\n');this.page.set(page);});}else{this.page.set(page);await this.load();}}
 start(){if(!this.confirmLeave())return;this.dirty=false;this.configDirty=false;this.catalogueEditing=false;this.workspaceEditing=false;this.form=blankForm();this.form.catalogueRevision=this.config()?.revision||0;this.form.checks=Object.entries(this.checks).map(([id,label])=>({id,label,result:'Unknown',evidence:''}));this.editingId=null;this.version=0;this.stage.set(0);this.page.set('editor');this.error.set('');this.notice.set('');}
 async open(id:number){if(!this.confirmLeave())return;await this.action(async()=>{const record=await this.api<ChangeEnvelope>('/changes/'+id);this.reports.set(await this.api<StoredReport[]>('/reports'));this.form=structuredClone(record.data);this.editingId=record.id;this.version=record.version;this.dirty=false;this.configDirty=false;this.catalogueEditing=false;this.workspaceEditing=false;this.stage.set(0);this.page.set('editor');});}
 async save(final:boolean){await this.action(async()=>{
  const payload=structuredClone(this.form);payload.status=final?'FINAL':'DRAFT';
  const record=await this.api<ChangeEnvelope>(this.editingId?'/changes/'+this.editingId:'/changes',{method:this.editingId?'PUT':'POST',body:JSON.stringify({data:payload,version:this.version})});
  this.form=structuredClone(record.data);this.editingId=record.id;this.version=record.version;this.dirty=false;
  this.reports.set(await this.api<StoredReport[]>('/reports'));
  this.notice.set(final?'Final record saved. The report reflects this revision.':'Draft saved. You can return and complete it later.');
 });}
 componentName(id:string){return this.form.manifest.find(x=>x.componentId===id)?.name||id;}
 async suggest(){await this.action(async()=>{
  const latest=await this.api<ConfigEnvelope>('/configuration');this.config.set(latest);
  const preview=await this.api<{catalogueRevision:number;impacts:Impact[]}>('/impact-preview',{method:'POST',body:JSON.stringify({componentIds:this.form.manifest.map(x=>x.componentId)})});
  let added=0;for(const i of preview.impacts){if(!this.form.impacts.some(x=>x.componentId===i.componentId&&x.instrument===i.instrument&&x.module===i.module&&x.flow===i.flow)){this.form.impacts.push(i);added++;}}
  this.form.impacts=[...this.form.impacts];this.form.catalogueRevision=preview.catalogueRevision;this.dirty=true;this.notice.set(added+' consumer rows added. Existing results retained. Review all rows, including obsolete mappings, and add any unlisted direct or indirect impacts.');
 });}
 addEnvironment(){if(!this.selectedEnvironment||!this.form.manifest.length)return;
  for(const c of this.form.manifest){if(this.form.deployments.some(x=>x.environment===this.selectedEnvironment&&x.componentId===c.componentId))continue;
   this.form.deployments.push({environment:this.selectedEnvironment,componentId:c.componentId,attemptId:'',packageRevision:this.form.releaseId,beforeVersion:'',expectedVersion:c.version,actualVersion:'',status:'Pending',verifier:'',verifiedAt:'',evidence:'',backupReference:'',postDeployment:''});}
  this.dirty=true;
 }
 addAttempt(d:Deployment){this.form.deployments.push({...structuredClone(d),attemptId:'',actualVersion:'',status:'Pending',verifier:'',verifiedAt:'',evidence:'',postDeployment:''});this.dirty=true;}
 removeDeployment(i:number){this.form.deployments.splice(i,1);this.dirty=true;}
 async download(){if(!this.editingId)return;if(this.dirty){this.error.set('Save your changes before generating the PDF.');return;}await this.savePdf(this.editingId,true);}
 reportFor(id:number){return this.reports().find(r=>r.changeId===id);}
 async savePdf(id:number, generate:boolean){
  await this.action(async()=>{
   const response=await fetch('/api/changes/'+id+'/report'+(generate?'':'/download'),{method:generate?'POST':'GET'});
   if(!response.ok){const error=await response.json().catch(()=>({detail:'PDF request failed'}));throw new Error(error.detail||'PDF request failed');}
   const blob=await response.blob();const url=URL.createObjectURL(blob);
   const link=document.createElement('a');link.href=url;link.download='tap-change-'+id+'.pdf';link.click();
   setTimeout(()=>URL.revokeObjectURL(url),1000);
   this.reports.set(await this.api<StoredReport[]>('/reports'));
   this.notice.set(generate?'PDF stored on the server and downloaded.':'Stored PDF downloaded.');
  });
 }

 updateCatalogue(data:Configuration){this.configDraft=data;for(const key of ['instruments','modules','componentTypes','environments'] as const)this.configText[key]=data[key].join('\n');this.configDirty=true;}
 updateManifest(items:ManifestItem[]){this.form.manifest=items;const ids=new Set(items.map(c=>c.componentId));this.form.impacts=this.form.impacts.filter(i=>ids.has(i.componentId));this.form.deployments=this.form.deployments.filter(d=>ids.has(d.componentId));this.dirty=true;}
 updateDeployments(items:Deployment[]){this.form.deployments=items;this.dirty=true;}
 updateImpacts(items:Impact[]){this.form.impacts=items;this.dirty=true;}
 markEditorDirty(event:Event){const element=event.target;if(element instanceof Element&&element.closest('tap-manifest-manager,tap-impact-manager,tap-packaging-manager,tap-deployment-manager'))return;this.dirty=true;}

 async saveConfiguration(){await this.action(async()=>{
  const data=structuredClone(this.configDraft);for(const key of ['instruments','modules','componentTypes','environments'] as const)data[key]=this.configText[key].split('\n').map(x=>x.trim()).filter(Boolean);
  const saved=await this.api<ConfigEnvelope>('/configuration',{method:'PUT',body:JSON.stringify({revision:this.configVersion,data})});this.config.set(saved);this.configDraft=structuredClone(saved.data);this.configVersion=saved.revision;this.configDirty=false;this.notice.set('Configuration saved. Review existing draft impact assessments against this new revision.');
 });}
}
