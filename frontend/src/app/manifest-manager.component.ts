import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Configuration, ManifestItem } from './models';
import { ModalComponent } from './modal.component';
import { PagerComponent } from './pager.component';
import { ComponentPickerComponent } from './component-picker.component';

@Component({selector:'tap-manifest-manager',standalone:true,imports:[FormsModule,ModalComponent,PagerComponent,ComponentPickerComponent],templateUrl:'./manifest-manager.component.html'})
export class ManifestManagerComponent{
 @Input() set items(value:ManifestItem[]){this.rows=value;this.page=Math.min(this.page,Math.max(0,Math.ceil(this.filtered.length/20)-1));}
 @Input() configuration:Configuration|null=null;
 @Output() changed=new EventEmitter<ManifestItem[]>();
 @Output() editingChanged=new EventEmitter<boolean>();
 rows:ManifestItem[]=[];query='';action='';page=0;picker=false;draft:ManifestItem|null=null;tab='change';edited=false;error='';
 get filtered(){const q=this.query.trim().toLowerCase();return this.rows.filter(c=>(!this.action||c.action===this.action)&&[c.name,c.type,c.packageFile,c.version].join(' ').toLowerCase().includes(q));}
 get visible(){return this.filtered.slice(this.page*20,(this.page+1)*20);}
 get ids(){return this.rows.map(c=>c.componentId);}
 get incomplete(){return this.rows.filter(c=>!c.description||!c.packageFile||!c.version).length;}
 openPicker(){this.picker=true;this.editingChanged.emit(true);}
 closePicker(){this.picker=false;this.editingChanged.emit(false);}
 addSelected(ids:string[]){
  const next=structuredClone(this.rows);
  for(const id of ids){const c=this.configuration?.components.find(x=>x.id===id);if(!c||next.some(x=>x.componentId===id))continue;
   next.push({componentId:c.id,name:c.name,type:c.type,shared:c.shared,action:'Modify',description:'',packageFile:'',version:'',deployOrder:next.length+1,dependencies:'',preservedFixes:'',deploymentSteps:'',rollback:'',unitTestEvidence:'',packaged:'Unknown',packageEvidence:''});}
  if(next.length>300){this.error='A change supports up to 300 components. Select fewer components.';return;}
  this.rows=next;this.changed.emit(next);this.closePicker();this.error='';
 }
 edit(c:ManifestItem){this.draft=structuredClone(c);this.edited=false;this.tab='change';this.error='';this.editingChanged.emit(true);}
 close(){if(this.edited&&!window.confirm('Discard this component detail edit?'))return;this.draft=null;this.error='';this.editingChanged.emit(false);}
 apply(){
  if(!this.draft)return;if(!Number.isInteger(this.draft.deployOrder)||this.draft.deployOrder<1){this.error='Deploy order must be a positive whole number.';return;}
  this.rows=this.rows.map(c=>c.componentId===this.draft!.componentId?structuredClone(this.draft!):c);
  this.changed.emit(this.rows);this.draft=null;this.error='';this.editingChanged.emit(false);
 }
 remove(){if(!this.draft||!window.confirm('Remove this component and its impact and deployment rows?'))return;this.rows=this.rows.filter(c=>c.componentId!==this.draft!.componentId);this.changed.emit(this.rows);this.draft=null;this.editingChanged.emit(false);}
}
