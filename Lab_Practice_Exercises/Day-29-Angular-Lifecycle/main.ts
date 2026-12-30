import {Component, Injectable, Input, Output, EventEmitter, inject, ViewChild, SimpleChanges} from '@angular/core'
import {bootstrapApplication} from '@angular/platform-browser'
import {CommonModule} from '@angular/common'
import {FormsModule,ReactiveFormsModule,FormBuilder,Validators} from '@angular/forms'
import {HttpClient,provideHttpClient} from '@angular/common/http'
import {ActivatedRoute,Router,RouterLink, RouterOutlet,provideRouter} from '@angular/router'
interface Student {studentId?:number;studentName:string;department:string;email:string;marks:number}
const data:Student[]=[
 {studentId:1,studentName:'Anu Rao',department:'CSIT',marks:91,email:'anu@example.org'},
 {studentId:2,studentName:'Ravi Kumar',department:'IT',marks:78,email:'ravi@example.org'},
 {studentId:3,studentName:'Meera Das',department:'ECE',marks:93,email:'meera@example.org'}
]
const empty:Student={studentName:'',department:'CSIT',email:'',marks:0}
@Component({selector:'lab-list',standalone:true,imports:[],template:`<section><h2>{{dept}} · {{seconds}} seconds</h2>@for(s of rows;track s.studentId){<div class="item">{{s.studentName}} <b>{{s.department}}</b></div>}</section>`})
class StudentComponent {@Input() dept='All';rows:Student[]=[];seconds=0;timer?:number;
load(){this.rows=data.filter(s=>this.dept==='All'||s.department===this.dept)}
ngOnInit(){console.log('ngOnInit');this.load();this.timer=window.setInterval(()=>this.seconds++,1000)}
ngOnChanges(changes:SimpleChanges){console.log('ngOnChanges',changes);this.load()}
ngOnDestroy(){clearInterval(this.timer);console.log('ngOnDestroy')}
ngDoCheck(){console.log('ngDoCheck')}
ngAfterContentInit(){console.log('ngAfterContentInit')}
ngAfterContentChecked(){console.log('ngAfterContentChecked')}
ngAfterViewInit(){console.log('ngAfterViewInit')}
ngAfterViewChecked(){console.log('ngAfterViewChecked')}
}
@Component({selector:'portal-root',standalone:true,imports:[StudentComponent],template:`<main><header>Student Portal <small>WTN · Day 29</small></header><h1>Lifecycle inspector</h1><section><button (click)="dept=dept==='All'?'IT':'All'">Change department</button><button class="alt" (click)="show=!show">{{show?'Remove':'Mount'}} list</button></section>@if(show){<lab-list [dept]="dept"/>}</main>`})
class App {dept='All';show=true}

bootstrapApplication(App,{providers:[provideHttpClient(),]}).catch(console.error)
