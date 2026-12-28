import {
  Component,
  Injectable,
  Input,
  Output,
  EventEmitter,
  inject,
  ViewChild,
  SimpleChanges,
} from "@angular/core";
import { bootstrapApplication } from "@angular/platform-browser";
import { CommonModule } from "@angular/common";
import {
  FormsModule,
  ReactiveFormsModule,
  FormBuilder,
  Validators,
} from "@angular/forms";
import { HttpClient, provideHttpClient } from "@angular/common/http";
import {
  ActivatedRoute,
  Router,
  RouterLink,
  RouterOutlet,
  provideRouter,
} from "@angular/router";
interface Student {
  studentId?: number;
  studentName: string;
  department: string;
  email: string;
  marks: number;
}
const data: Student[] = [
  {
    studentId: 1,
    studentName: "Anu Rao",
    department: "CSIT",
    marks: 91,
    email: "anu@example.org",
  },
  {
    studentId: 2,
    studentName: "Ravi Kumar",
    department: "IT",
    marks: 78,
    email: "ravi@example.org",
  },
  {
    studentId: 3,
    studentName: "Meera Das",
    department: "ECE",
    marks: 93,
    email: "meera@example.org",
  },
];
const empty: Student = {
  studentName: "",
  department: "CSIT",
  email: "",
  marks: 0,
};
@Component({
  selector: "portal-root",
  standalone: true,
  imports: [FormsModule, ReactiveFormsModule],
  template: `<main>
    <header>Student Portal <small>WTN · Day 32</small></header>
    <h1>Student registration</h1>
    <section>
      <button (click)="switchMode(false)">Template-driven</button
      ><button (click)="switchMode(true)">Reactive</button>
      <h2>{{ reactive ? "Reactive form" : "Template-driven form" }}</h2>
      @if (reactive) {
        <form [formGroup]="form" (ngSubmit)="submitReactive()">
          <label
            >Student name<input
              name="studentName"
              type="text"
              required
              minlength="2"
              pattern=".*[a-zA-Z].*"
              formControlName="studentName"
          /></label>
          @if (
            form.controls.studentName.invalid &&
            (form.controls.studentName.touched || attempted)
          ) {
            <p class="error">Enter at least two characters with a letter.</p>
          }
          <label
            >Department<input
              name="department"
              type="text"
              required
              pattern="[A-Za-z ]{2,20}"
              formControlName="department"
          /></label>
          @if (
            form.controls.department.invalid &&
            (form.controls.department.touched || attempted)
          ) {
            <p class="error">Use 2 to 20 letters or spaces.</p>
          }
          <label
            >Email<input
              name="email"
              type="email"
              required
              email
              formControlName="email"
          /></label>
          @if (
            form.controls.email.invalid &&
            (form.controls.email.touched || attempted)
          ) {
            <p class="error">Enter a valid email address.</p>
          }
          <label
            >Marks<input
              name="marks"
              type="number"
              required
              min="0"
              max="100"
              formControlName="marks"
          /></label>
          @if (
            form.controls.marks.invalid &&
            (form.controls.marks.touched || attempted)
          ) {
            <p class="error">Enter marks from 0 to 100.</p>
          }
          <button>Register</button>
        </form>
      } @else {
        <form #f="ngForm" (ngSubmit)="save(f.valid)">
          <label
            >Student name<input
              name="studentName"
              type="text"
              required
              minlength="2"
              pattern=".*[a-zA-Z].*"
              [(ngModel)]="student.studentName"
              #studentName="ngModel"
          /></label>
          @if (studentName.invalid && (studentName.touched || attempted)) {
            <p class="error">Enter at least two characters with a letter.</p>
          }
          <label
            >Department<input
              name="department"
              type="text"
              required
              pattern="[A-Za-z ]{2,20}"
              [(ngModel)]="student.department"
              #department="ngModel"
          /></label>
          @if (department.invalid && (department.touched || attempted)) {
            <p class="error">Use 2 to 20 letters or spaces.</p>
          }
          <label
            >Email<input
              name="email"
              type="email"
              required
              email
              [(ngModel)]="student.email"
              #email="ngModel"
          /></label>
          @if (email.invalid && (email.touched || attempted)) {
            <p class="error">Enter a valid email address.</p>
          }
          <label
            >Marks<input
              name="marks"
              type="number"
              required
              min="0"
              max="100"
              [(ngModel)]="student.marks"
              #marks="ngModel"
          /></label>
          @if (marks.invalid && (marks.touched || attempted)) {
            <p class="error">Enter marks from 0 to 100.</p>
          }
          <button>Register</button>
        </form>
      }
      @if (message) {
        <output>{{ message }}</output>
      }
    </section>
  </main>`,
})
class App {
  student = { ...empty };
  http = inject(HttpClient);
  attempted = false;
  message = "";
  save(valid: boolean | null) {
    this.attempted = true;
    if (!valid) return;
    this.message = "Saving…";
    this.http
      .post<Student>("/api/students", this.student)
      .subscribe({
        next: (s) => (this.message = "Registered " + s.studentName),
        error: () => (this.message = "Save failed. Check the email and API."),
      });
  }
  reactive = false;
  switchMode(flag: boolean) {
    this.reactive = flag;
    this.attempted = false;
    this.message = "";
  }
  form = inject(FormBuilder).nonNullable.group({
    studentName: [
      "",
      [
        Validators.required,
        Validators.minLength(2),
        Validators.pattern(/.*[a-zA-Z].*/),
      ],
    ],
    department: [
      "CSIT",
      [Validators.required, Validators.pattern(/^[A-Za-z ]{2,20}$/)],
    ],
    email: ["", [Validators.required, Validators.email]],
    marks: [0, [Validators.required, Validators.min(0), Validators.max(100)]],
  });
  submitReactive() {
    this.attempted = true;
    if (this.form.invalid) return;
    this.student = this.form.getRawValue();
    this.save(true);
  }
}

bootstrapApplication(App, { providers: [provideHttpClient()] }).catch(
  console.error,
);
