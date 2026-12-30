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
@Component({selector:'lab-header',standalone:true,imports:[],template:`<div class="row"><img width="38" src="assets/book.svg" alt="">Academic records</div>`})
class Header {}
@Component({selector:'lab-home',standalone:true,imports:[],template:`<section class="hero"><small>Student home</small><h2>Welcome back, Anu</h2>View your current programme and marks.</section>`})
class Home {}
@Component({selector:'lab-student',standalone:true,imports:[],template:`<article><small>Student profile</small><h2>{{student.studentName}}</h2>{{student.department}} · {{student.marks}} / 100</article>`})
class StudentComponent {student=data[0]}
@Component({selector:'lab-footer',standalone:true,imports:[],template:`<footer>Academic services · Student Management System</footer>`})
class Footer {}
@Component({selector:'portal-root',standalone:true,imports:[Header,Home,StudentComponent,Footer],template:`<main><header>Student Portal <small>WTN · Day 25</small></header><h1>Campus home</h1><lab-header/><lab-home/><lab-student/><lab-footer/></main>`})
export class App {}
