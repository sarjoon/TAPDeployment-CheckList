import { AfterViewInit, Component, ElementRef, EventEmitter, Input, OnDestroy, Output, ViewChild } from '@angular/core';

@Component({
 selector:'tap-modal', standalone:true,
 template:`<dialog #dialog class="workspace-dialog" [attr.aria-label]="title" (cancel)="$event.preventDefault(); dismissed.emit()" (click)="backdrop($event)"><ng-content /></dialog>`
})
export class ModalComponent implements AfterViewInit,OnDestroy {
 @Input() title='Editor';
 @Output() dismissed=new EventEmitter<void>();
 @ViewChild('dialog',{static:true}) dialog!:ElementRef<HTMLDialogElement>;
 private opener:HTMLElement|null=null;
 ngAfterViewInit(){this.opener=document.activeElement instanceof HTMLElement?document.activeElement:null;this.dialog.nativeElement.showModal();}
 ngOnDestroy(){this.dialog.nativeElement.close();const opener=this.opener;queueMicrotask(()=>{if(opener?.isConnected)opener.focus({preventScroll:true});});}
 backdrop(event:MouseEvent){const element=this.dialog.nativeElement;if(event.target!==element)return;const r=element.getBoundingClientRect();if(event.clientX<r.left||event.clientX>r.right||event.clientY<r.top||event.clientY>r.bottom)this.dismissed.emit();}
}
