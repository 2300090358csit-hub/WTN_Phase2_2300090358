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
@Component({selector:'portal-root',standalone:true,imports:[CommonModule,FormsModule],template:`<main><header>Student Portal <small>WTN · Day 27</small></header><h1>Department results</h1><section><label>Department<select [(ngModel)]="dept"><option>All</option><option>IT</option><option>ECE</option><option>CSIT</option></select></label>
@if(rows.length){@for(s of rows;track s.studentId){<div [ngClass]="'item'" [ngStyle]="{'color':s.marks>=90?'#066650':'#384763'}"><strong>{{s.studentName|uppercase}}</strong>{{s.email|lowercase}} · {{date|date:'dd MMM yyyy'}} · {{fee|currency:'INR'}} <b>{{s.marks|number:'1.1-1'}} / 100</b></div>}}@else{No records}
@switch(dept){@case('All'){<p>All departments</p>}@default{<p>{{dept}} cohort</p>}}</section>
<section *ngIf="rows.length"><small>Summary · {{rows.length}}</small><p><span *ngFor="let s of rows">{{s.studentName}} · </span></p><span [ngSwitch]="dept"><span *ngSwitchCase="'All'">Combined list</span><span *ngSwitchDefault>Filtered list</span></span></section></main>`})
class App {dept='All';date=new Date(2026,6,1);fee=4250;get rows(){return data.filter(s=>this.dept==='All'||s.department===this.dept)}}

bootstrapApplication(App,{providers:[provideHttpClient(),]}).catch(console.error)
