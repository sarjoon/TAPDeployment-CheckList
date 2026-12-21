import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Deployment, ManifestItem } from './models';
import { ModalComponent } from './modal.component';
import { PagerComponent } from './pager.component';
@Component({selector:'tap-deployment-manager',standalone:true,imports:[FormsModule,ModalComponent,PagerComponent],templateUrl:'./deployment-manager.component.html'})
export class DeploymentManagerComponent{
 @Input() set items(value:Deployment[]){this.rows=value;this.page=Math.min(this.page,Math.max(0,Math.ceil(this.filtered.length/20)-1));}
 @Input() manifest:ManifestItem[]=[];
 @Output() changed=new EventEmitter<Deployment[]>();@Output() editingChanged=new EventEmitter<boolean>();
 rows:Deployment[]=[];query='';environment='';status='';page=0;draft:Deployment|null=null;index=-1;edited=false;
 name(id:string){return this.manifest.find(c=>c.componentId===id)?.name||id;}
 get environments(){return [...new Set(this.rows.map(d=>d.environment))];}
 get filtered(){const q=this.query.trim().toLowerCase();return this.rows.map((item,index)=>({item,index})).filter(r=>(!this.environment||r.item.environment===this.environment)&&(!this.status||r.item.status===this.status)&&[this.name(r.item.componentId),r.item.environment,r.item.attemptId,r.item.packageRevision].join(' ').toLowerCase().includes(q));}
 get visible(){return this.filtered.slice(this.page*20,(this.page+1)*20);}
 historical(index:number){const d=this.rows[index];return this.rows.slice(index+1).some(x=>x.environment===d.environment&&x.componentId===d.componentId);}
 open(index:number){this.index=index;this.draft=structuredClone(this.rows[index]);this.edited=false;this.editingChanged.emit(true);}
 newAttempt(){if(!this.draft)return;if(this.edited&&!window.confirm('Discard the current edit and create a new deployment attempt?'))return;this.index=-1;this.draft={...structuredClone(this.draft),attemptId:'',actualVersion:'',status:'Pending',verifier:'',verifiedAt:'',evidence:'',postDeployment:''};this.edited=false;}
 close(){if(this.edited&&!window.confirm('Discard this deployment verification edit?'))return;this.draft=null;this.editingChanged.emit(false);}
 apply(){if(!this.draft)return;const next=structuredClone(this.rows);if(this.index<0)next.push(structuredClone(this.draft));else next[this.index]=structuredClone(this.draft);this.rows=next;this.changed.emit(next);this.draft=null;this.editingChanged.emit(false);}
 remove(){if(this.index<0||!window.confirm('Remove this deployment verification row?'))return;this.rows=this.rows.filter((_,n)=>n!==this.index);this.changed.emit(this.rows);this.draft=null;this.editingChanged.emit(false);}
}
