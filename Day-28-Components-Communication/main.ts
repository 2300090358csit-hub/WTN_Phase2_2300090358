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
@Component({selector:'student-card',standalone:true,imports:[],template:`<small>{{student.department}}</small><h2>{{student.studentName}}</h2><p>{{student.email}}</p>`})
class StudentCard {@Input({required:true}) student!:Student}
@Component({selector:'lab-child',standalone:true,imports:[StudentCard],template:`<article><student-card [student]="student"/><button (click)="selected.emit(student)">Select</button></article>`})
class ChildComponent {@Input({required:true}) student!:Student; @Output() selected=new EventEmitter<Student>()}
@Component({selector:'portal-root',standalone:true,imports:[ChildComponent],template:`<main><header>Student Portal <small>WTN · Day 28</small></header><h1>Choose a student</h1><div class="grid">@for(s of rows;track s.studentId){<lab-child [student]="s" (selected)="active=$event"/>}</div><output>Selected · {{active.studentName}} · {{active.marks}} / 100</output></main>`})
class ParentComponent {rows=data;active=data[0]}

bootstrapApplication(ParentComponent,{providers:[provideHttpClient(),]}).catch(console.error)
