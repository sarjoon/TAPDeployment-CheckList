import { Component, EventEmitter, Input, Output } from '@angular/core';
@Component({selector:'tap-pager',standalone:true,template:`
 <div class="pagination"><span>{{total ? page*size+1 : 0}}–{{Math.min((page+1)*size,total)}} of {{total}} {{label}}</span><div class="actions"><button type="button" [attr.aria-label]="'Previous '+label+' page'" [disabled]="page===0" (click)="pageChange.emit(page-1)">← Previous</button><span>Page {{page+1}} of {{pages}}</span><button type="button" [attr.aria-label]="'Next '+label+' page'" [disabled]="page+1>=pages" (click)="pageChange.emit(page+1)">Next →</button></div></div>`})
export class PagerComponent{
 @Input() total=0;@Input() page=0;@Input() size=20;@Input() label='items';
 @Output() pageChange=new EventEmitter<number>();
 readonly Math=Math;
 get pages(){return Math.max(1,Math.ceil(this.total/this.size));}
}
