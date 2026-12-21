import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ManifestItem } from './models';
import { ModalComponent } from './modal.component';
import { PagerComponent } from './pager.component';
@Component({selector:'tap-packaging-manager',standalone:true,imports:[FormsModule,ModalComponent,PagerComponent],template:`
<section class="panel catalogue-panel"><div class="panel-header"><div><h2>Package reconciliation <span class="heading-count">{{rows.length}}</span></h2><p>Review inclusion and evidence for one component at a time.</p></div></div>
 <div class="table-toolbar"><label class="grow">Search package<input aria-label="Search package components" [(ngModel)]="query" (ngModelChange)="page=0" placeholder="Component name, file or version"></label><label>Inclusion<select aria-label="Filter package inclusion" [(ngModel)]="result" (ngModelChange)="page=0"><option value="">All results</option><option>Unknown</option><option>Yes</option><option>No</option><option>N/A</option></select></label></div>
 <div class="table-scroll"><table aria-label="Package reconciliation"><thead><tr><th>Component</th><th>Package file</th><th>Version</th><th>Packaged?</th><th>Evidence</th><th></th></tr></thead><tbody>@for(c of visible;track c.componentId){<tr><td><strong>{{c.name}}</strong></td><td><span class="evidence-preview" [title]="c.packageFile">{{c.packageFile||'Not entered'}}</span></td><td>{{c.version||'—'}}</td><td><span class="badge" [class.final]="c.packaged==='Yes'">{{c.packaged}}</span></td><td><span class="evidence-preview" [title]="c.packageEvidence">{{c.packageEvidence||'Not recorded'}}</span></td><td><button class="text-button" [attr.aria-label]="'Review packaging '+c.name" (click)="open(c)">Review</button></td></tr>}@empty{<tr><td colspan="6" class="table-empty">No matching package components.</td></tr>}</tbody></table></div><tap-pager [total]="filtered.length" [page]="page" label="package components" (pageChange)="page=$event" />
</section>
@if(draft;as c){<tap-modal title="Component packaging review" (dismissed)="close()"><header class="dialog-header"><div><p class="eyebrow">PACKAGE RECONCILIATION</p><h2>{{c.name}}</h2><p>{{c.action}} · {{c.version||'Version not set'}} · {{c.packageFile||'Package file not set'}}</p></div><button class="icon-button" aria-label="Close packaging review" (click)="close()">×</button></header><div class="dialog-body" (input)="edited=true" (change)="edited=true"><div class="form-grid"><label>Packaged?<select aria-label="Component packaged" [(ngModel)]="c.packaged"><option>Unknown</option><option>Yes</option><option>No</option><option>N/A</option></select></label><label class="full">Inclusion / prerequisite evidence<textarea [(ngModel)]="c.packageEvidence" maxlength="2000" rows="6"></textarea></label></div></div><footer class="dialog-footer"><span>Include comparison evidence or explain the unchanged prerequisite.</span><div class="actions"><button (click)="close()">Cancel</button><button class="primary" (click)="apply()">Apply packaging review</button></div></footer></tap-modal>}
`})
export class PackagingManagerComponent{
 @Input() set items(value:ManifestItem[]){this.rows=value;this.page=Math.min(this.page,Math.max(0,Math.ceil(this.filtered.length/20)-1));}
 @Output() changed=new EventEmitter<ManifestItem[]>();@Output() editingChanged=new EventEmitter<boolean>();
 rows:ManifestItem[]=[];query='';result='';page=0;draft:ManifestItem|null=null;edited=false;
 get filtered(){const q=this.query.trim().toLowerCase();return this.rows.filter(c=>(!this.result||c.packaged===this.result)&&[c.name,c.packageFile,c.version].join(' ').toLowerCase().includes(q));}
 get visible(){return this.filtered.slice(this.page*20,(this.page+1)*20);}
 open(c:ManifestItem){this.draft=structuredClone(c);this.edited=false;this.editingChanged.emit(true);}
 close(){if(this.edited&&!window.confirm('Discard this packaging review edit?'))return;this.draft=null;this.editingChanged.emit(false);}
 apply(){if(!this.draft)return;this.rows=this.rows.map(c=>c.componentId===this.draft!.componentId?structuredClone(this.draft!):c);this.changed.emit(this.rows);this.draft=null;this.editingChanged.emit(false);}
}
