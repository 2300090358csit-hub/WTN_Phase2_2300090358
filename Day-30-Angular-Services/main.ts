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
@Injectable({providedIn:'root'})
class StudentService{
 private rows=[...data];private next=4
 getStudents(){return this.rows}
 getStudentById(id:number){return this.rows.find(s=>s.studentId===id)}
 addStudent(name:string){this.rows.push({...empty,studentId:this.next++,studentName:name})}
 updateStudent(id:number,name:string){this.rows=this.rows.map(s=>s.studentId===id?{...s,studentName:name}:s)}
 deleteStudent(id:number){this.rows=this.rows.filter(s=>s.studentId!==id)}
}
@Component({selector:'portal-root',standalone:true,imports:[FormsModule],template:`<main><header>Student Portal <small>WTN · Day 30</small></header><h1>Student service</h1><section><label>Student name<input [(ngModel)]="name"></label><button [disabled]="!name.trim()" (click)="save()">{{id?'Save':'Add'}}</button></section><section>@for(s of service.getStudents();track s.studentId){<div class="item"><strong>{{s.studentName}}</strong><b>{{s.department}}</b><button class="alt" (click)="edit(s.studentId!)">Edit</button><button class="danger" (click)="remove(s.studentId!)">Delete</button></div>}</section></main>`})
class StudentComponent {service=inject(StudentService);name='';id=0;edit(id:number){this.id=id;this.name=this.service.getStudentById(id)!.studentName}
save(){if(this.id)this.service.updateStudent(this.id,this.name.trim());else this.service.addStudent(this.name.trim());this.reset()}
remove(id:number){this.service.deleteStudent(id);if(this.id===id)this.reset()}
reset(){this.name='';this.id=0}}

bootstrapApplication(StudentComponent,{providers:[provideHttpClient(),]}).catch(console.error)
