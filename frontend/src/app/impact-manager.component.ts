import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Configuration, Impact, ManifestItem } from './models';
import { ModalComponent } from './modal.component';
import { PagerComponent } from './pager.component';

@Component({selector:'tap-impact-manager',standalone:true,imports:[FormsModule,ModalComponent,PagerComponent],templateUrl:'./impact-manager.component.html'})
export class ImpactManagerComponent {
 @Input() set items(value:Impact[]){this.rows=value;this.page=Math.min(this.page,Math.max(0,Math.ceil(this.filtered.length/20)-1));}
 @Input() manifest:ManifestItem[]=[];@Input() configuration:Configuration|null=null;
 @Output() changed=new EventEmitter<Impact[]>();@Output() editingChanged=new EventEmitter<boolean>();
 rows:Impact[]=[];query='';instrument='';result='';page=0;draft:Impact|null=null;index=-1;edited=false;error='';
 get filtered(){const q=this.query.trim().toLowerCase();return this.rows.map((item,index)=>({item,index})).filter(r=>(!this.instrument||r.item.instrument===this.instrument)&&(!this.result||r.item.result===this.result)&&[this.name(r.item.componentId),r.item.instrument,r.item.module,r.item.flow,r.item.testIds,r.item.owner].join(' ').toLowerCase().includes(q));}
 get visible(){return this.filtered.slice(this.page*20,(this.page+1)*20);}
 get passed(){return this.rows.filter(i=>i.required&&i.result==='Passed').length;}
 get required(){return this.rows.filter(i=>i.required).length;}
 name(id:string){return this.manifest.find(c=>c.componentId===id)?.name||id;}
 open(index=-1){
  if(!this.manifest.length){this.error='Add a component before recording impact.';return;}
  this.index=index;this.draft=index<0?{componentId:this.manifest[0].componentId,instrument:this.configuration?.instruments[0]||'',module:this.configuration?.modules[0]||'',flow:'',reason:'',required:true,exclusion:'',testIds:'',owner:'',result:'Not run',evidence:''}:structuredClone(this.rows[index]);
  this.edited=false;this.error='';this.editingChanged.emit(true);
 }
 close(){if(this.edited&&!window.confirm('Discard this regression edit?'))return;this.draft=null;this.error='';this.editingChanged.emit(false);}
 apply(){
  const i=this.draft;if(!i)return;i.flow=i.flow.trim();
  if(!i.componentId||!i.instrument||!i.module||!i.flow){this.error='Complete the component, instrument, module and business flow.';return;}
  const next=structuredClone(this.rows);if(this.index<0)next.push(structuredClone(i));else next[this.index]=structuredClone(i);
  this.rows=next;this.changed.emit(next);this.draft=null;this.error='';this.editingChanged.emit(false);
 }
 remove(){if(this.index<0||!window.confirm('Remove this regression assessment? Catalogue suggestions may add it again on refresh.'))return;const next=this.rows.filter((_,n)=>n!==this.index);this.rows=next;this.changed.emit(next);this.draft=null;this.editingChanged.emit(false);}
}
