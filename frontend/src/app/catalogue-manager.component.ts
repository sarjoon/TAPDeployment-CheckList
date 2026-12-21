import { createComponentId } from './component-id';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ComponentDefinition, Configuration, Consumer } from './models';
import { ModalComponent } from './modal.component';
import { PagerComponent } from './pager.component';

@Component({selector:'tap-catalogue-manager',standalone:true,imports:[FormsModule,ModalComponent,PagerComponent],templateUrl:'./catalogue-manager.component.html'})
export class CatalogueManagerComponent {
 @Input() set configuration(value:Configuration){this.catalogue=structuredClone(value);this.clampPages();}
 @Input() busy=false;
 @Output() changed=new EventEmitter<Configuration>();
 @Output() editingChanged=new EventEmitter<boolean>();
 catalogue:Configuration={instruments:[],modules:[],componentTypes:[],environments:[],components:[]};
 tab:'components'|'directory'|'lists'='components';
 query='';type='';module='';scope='';sort='name';page=0;
 directoryQuery='';directoryInstrument='';directoryModule='';directoryPage=0;
 component:ComponentDefinition|null=null;componentIsNew=false;componentTab:'details'|'consumers'='details';componentDirty=false;
 consumer:Consumer|null=null;consumerIndex=-1;consumerDirty=false;consumerQuery='';consumerInstrument='';consumerPage=0;
 lists:{instruments:string;modules:string;componentTypes:string;environments:string}|null=null;
 localError='';
 get totalConsumers(){return this.catalogue.components.reduce((n,c)=>n+c.consumers.length,0);}
 get sharedCount(){return this.catalogue.components.filter(c=>c.shared).length;}
 get filtered(){const q=this.query.trim().toLowerCase();return this.catalogue.components.filter(c=>(!this.type||c.type===this.type)&&(!this.module||c.module===this.module)&&(!this.scope||(this.scope==='shared')===c.shared)&&[c.name,c.owner,c.type,c.module].join(' ').toLowerCase().includes(q)).sort((a,b)=>this.sort==='consumers'?b.consumers.length-a.consumers.length||a.name.localeCompare(b.name):a.name.localeCompare(b.name));}
 get visible(){return this.filtered.slice(this.page*20,(this.page+1)*20);}
 get directory(){const q=this.directoryQuery.trim().toLowerCase();return this.catalogue.components.flatMap(c=>c.consumers.map((consumer,index)=>({component:c,consumer,index}))).filter(r=>(!this.directoryInstrument||r.consumer.instrument===this.directoryInstrument)&&(!this.directoryModule||r.consumer.module===this.directoryModule)&&[r.component.name,r.consumer.instrument,r.consumer.module,r.consumer.flow,r.consumer.testIds].join(' ').toLowerCase().includes(q));}
 get visibleDirectory(){return this.directory.slice(this.directoryPage*20,(this.directoryPage+1)*20);}
 get consumers(){const q=this.consumerQuery.trim().toLowerCase();return (this.component?.consumers||[]).map((item,index)=>({item,index})).filter(r=>(!this.consumerInstrument||r.item.instrument===this.consumerInstrument)&&[r.item.instrument,r.item.module,r.item.flow,r.item.testIds,r.item.evidence].join(' ').toLowerCase().includes(q));}
 get visibleConsumers(){return this.consumers.slice(this.consumerPage*10,(this.consumerPage+1)*10);}
 reset(){this.query='';this.type='';this.module='';this.scope='';this.sort='name';this.page=0;}
 openComponent(source?:ComponentDefinition){
  this.component=source?structuredClone(source):{id:createComponentId(),name:'',type:this.catalogue.componentTypes[0]||'',module:this.catalogue.modules[0]||'',owner:'',shared:false,consumers:[]};
  this.componentIsNew=!source;this.componentTab='details';this.componentDirty=false;this.consumer=null;this.consumerQuery='';this.consumerInstrument='';this.consumerPage=0;this.localError='';this.editingChanged.emit(true);
 }
 openDirectory(component:ComponentDefinition,index:number){this.openComponent(component);this.componentTab='consumers';this.openConsumer(index);}
 closeComponent(){
  if((this.componentDirty||this.consumerDirty)&&!window.confirm('Discard unapplied component or consumer edits?'))return;
  this.component=null;this.consumer=null;this.consumerDirty=false;this.localError='';this.editingChanged.emit(false);
 }
 applyComponent(){
  const c=this.component;if(!c)return;
  c.name=c.name.trim();c.owner=c.owner.trim();
  if(!c.name||!c.type||!c.module){this.localError='Complete the object name, component type and owning module.';return;}
  if(this.consumer){this.localError='Apply or cancel the consumer edit first.';return;}
  const index=this.catalogue.components.findIndex(x=>x.id===c.id);
  if(index<0){if(this.catalogue.components.length>=500){this.localError='The catalogue supports up to 500 components.';return;}this.catalogue.components.push(structuredClone(c));}
  else this.catalogue.components[index]=structuredClone(c);
  this.emit();this.component=null;this.localError='';this.editingChanged.emit(false);
 }
 removeComponent(){
  if(!this.component||!window.confirm('Remove this component and its consumer mappings from the catalogue? Saved change snapshots remain intact.'))return;
  this.catalogue.components=this.catalogue.components.filter(c=>c.id!==this.component!.id);this.emit();this.component=null;this.consumer=null;this.editingChanged.emit(false);
 }
 openConsumer(index=-1){
  this.consumerIndex=index;
  this.consumer=index<0?{instrument:this.catalogue.instruments[0]||'',module:this.catalogue.modules[0]||'',flow:'',evidence:'',testIds:''}:structuredClone(this.component!.consumers[index]);
  this.consumerDirty=false;this.localError='';
 }
 cancelConsumer(){if(this.consumerDirty&&!window.confirm('Discard this consumer edit?'))return;this.consumer=null;this.consumerDirty=false;this.localError='';}
 applyConsumer(){
  if(!this.component||!this.consumer)return;
  const c=this.consumer;c.flow=c.flow.trim();
  if(!c.instrument||!c.module||!c.flow){this.localError='Complete the instrument, module and business flow.';return;}
  const key=(v:Consumer)=>[v.instrument,v.module,v.flow].map(x=>x.trim().toLowerCase()).join(' / ');
  if(this.component.consumers.some((x,n)=>n!==this.consumerIndex&&key(x)===key(c))){this.localError='This instrument, module and flow already exists for this component.';return;}
  if(this.consumerIndex<0){if(this.component.consumers.length>=2000){this.localError='A component supports up to 2,000 consumer mappings.';return;}this.component.consumers.push(structuredClone(c));}
  else this.component.consumers[this.consumerIndex]=structuredClone(c);
  this.componentDirty=true;this.consumer=null;this.consumerDirty=false;this.localError='';this.consumerPage=0;
 }
 removeConsumer(index:number){if(!this.component||!window.confirm('Remove this consumer mapping?'))return;this.component.consumers.splice(index,1);this.componentDirty=true;this.consumerPage=Math.min(this.consumerPage,Math.max(0,Math.ceil(this.consumers.length/10)-1));}
 editLists(){this.lists={instruments:this.catalogue.instruments.join('\n'),modules:this.catalogue.modules.join('\n'),componentTypes:this.catalogue.componentTypes.join('\n'),environments:this.catalogue.environments.join('\n')};this.localError='';this.editingChanged.emit(true);}
 closeLists(){if(!window.confirm('Discard this reference-list edit?'))return;this.lists=null;this.localError='';this.editingChanged.emit(false);}
 applyLists(){
  if(!this.lists)return;const next=structuredClone(this.catalogue);
  for(const key of ['instruments','modules','componentTypes','environments'] as const){
   const values=this.lists[key].split('\n').map(x=>x.trim()).filter(Boolean);
   if(!values.length||values.length>100||new Set(values.map(x=>x.toLowerCase())).size!==values.length||values.some(x=>x.length>120)){this.localError='Each list needs 1–100 unique values, each at most 120 characters.';return;}next[key]=values;
  }
  for(const c of next.components){
   if(!next.modules.includes(c.module)||!next.componentTypes.includes(c.type)||c.consumers.some(u=>!next.instruments.includes(u.instrument)||!next.modules.includes(u.module))){this.localError='A removed value is still used by '+c.name+'. Update its mappings before removing that value.';return;}
  }
  this.catalogue=next;this.emit();this.lists=null;this.localError='';this.editingChanged.emit(false);
 }
 private emit(){this.clampPages();this.changed.emit(structuredClone(this.catalogue));}
 private clampPages(){this.page=Math.min(this.page,Math.max(0,Math.ceil(this.filtered.length/20)-1));this.directoryPage=Math.min(this.directoryPage,Math.max(0,Math.ceil(this.directory.length/20)-1));}
}
