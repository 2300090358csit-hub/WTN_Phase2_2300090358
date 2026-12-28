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
@Component({selector:'portal-root',standalone:true,imports:[FormsModule],template:`<main><header>Student Portal <small>WTN · Day 26</small></header><h1>Edit your profile</h1><div class="grid"><section><label>Name<input [(ngModel)]="name"></label><label>Department<input [(ngModel)]="dept"></label><button [disabled]="!name.trim() || !dept.trim()" (click)="save()">Save profile</button></section><section class="hero"><small>Live preview</small><h2>{{name}}</h2><p>{{dept}}</p>{{saved}}</section></div></main>`})
class StudentComponent {name='Anu Rao';dept='CSIT';saved='';save(){this.saved='Saved '+this.name+' · '+this.dept}}

bootstrapApplication(StudentComponent,{providers:[provideHttpClient(),]}).catch(console.error)
