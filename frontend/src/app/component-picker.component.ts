import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ComponentDefinition } from './models';
import { ModalComponent } from './modal.component';
import { PagerComponent } from './pager.component';

@Component({selector:'tap-component-picker',standalone:true,imports:[FormsModule,ModalComponent,PagerComponent],template:`
<tap-modal title="Add components to change" (dismissed)="dismissed.emit()">
 <header class="dialog-header"><div><p class="eyebrow">COMPONENT CATALOGUE</p><h2>Add components to this change</h2><p>Select across pages. Components already in the manifest are marked.</p></div><button class="icon-button" aria-label="Close component picker" (click)="dismissed.emit()">×</button></header>
 <div class="dialog-body">
  <div class="table-toolbar"><label class="grow">Search catalogue<input aria-label="Search component picker" [(ngModel)]="query" (ngModelChange)="page=0" placeholder="Object name, type, module or owner"></label><label>Type<select aria-label="Picker component type" [(ngModel)]="type" (ngModelChange)="page=0"><option value="">All types</option>@for(v of types;track v){<option>{{v}}</option>}</select></label><label>Module<select aria-label="Picker module" [(ngModel)]="module" (ngModelChange)="page=0"><option value="">All modules</option>@for(v of modules;track v){<option>{{v}}</option>}</select></label></div>
  <div class="selection-bar"><span><strong>{{checked.size}}</strong> selected across all pages</span><div class="actions"><button (click)="selectVisible()">Select this page</button><button class="text-button" (click)="checked.clear()">Clear selection</button></div></div>
  <div class="table-scroll"><table aria-label="Component picker"><thead><tr><th class="selection-cell">Select</th><th>Component</th><th>Type / module</th><th>Consumers</th><th>Scope</th></tr></thead><tbody>
   @for(c of visible;track c.id){<tr><td><input type="checkbox" [attr.aria-label]="'Select '+c.name" [checked]="included(c.id)||checked.has(c.id)" [disabled]="included(c.id)" (change)="toggle(c.id)"></td><td><strong>{{c.name}}</strong><span class="cell-sub">{{included(c.id)?'Already included':c.owner||'Owner not set'}}</span></td><td>{{c.type}}<span class="cell-sub">{{c.module}}</span></td><td>{{c.consumers.length}}</td><td><span class="scope-pill" [class.shared]="c.shared">{{c.shared?'Shared':'Specific'}}</span></td></tr>}
   @empty{<tr><td colspan="5" class="table-empty">No components match these filters.</td></tr>}
  </tbody></table></div>
  <tap-pager [total]="filtered.length" [page]="page" label="catalogue components" (pageChange)="page=$event" />
 </div>
 <footer class="dialog-footer"><span>Only selected components will be added.</span><div class="actions"><button (click)="dismissed.emit()">Cancel</button><button class="primary" [disabled]="!checked.size" (click)="addSelected()">Add selected ({{checked.size}})</button></div></footer>
</tap-modal>`
})
export class ComponentPickerComponent {
 @Input() components:ComponentDefinition[]=[];@Input() existingIds:string[]=[];
 @Output() selected=new EventEmitter<string[]>();@Output() dismissed=new EventEmitter<void>();
 query='';type='';module='';page=0;checked=new Set<string>();
 get types(){return [...new Set(this.components.map(c=>c.type))].sort();}
 get modules(){return [...new Set(this.components.map(c=>c.module))].sort();}
 get filtered(){const q=this.query.trim().toLowerCase();return this.components.filter(c=>(!this.type||c.type===this.type)&&(!this.module||c.module===this.module)&&[c.name,c.type,c.module,c.owner].join(' ').toLowerCase().includes(q)).sort((a,b)=>a.name.localeCompare(b.name));}
 get visible(){return this.filtered.slice(this.page*20,(this.page+1)*20);}
 included(id:string){return this.existingIds.includes(id);}
 addSelected(){this.selected.emit(Array.from(this.checked));}
 toggle(id:string){if(this.checked.has(id))this.checked.delete(id);else this.checked.add(id);}
 selectVisible(){for(const c of this.visible)if(!this.included(c.id))this.checked.add(c.id);}
}
