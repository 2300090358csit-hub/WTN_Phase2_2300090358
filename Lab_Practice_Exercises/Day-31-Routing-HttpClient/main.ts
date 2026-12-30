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
  selector: "lab-home",
  standalone: true,
  imports: [],
  template: `<section class="hero">
    <small>Academic records</small>
    <h2>Student workspace</h2>
    Use Students to open a record or add a new student.
  </section>`,
})
class Home {}
@Component({
  selector: "lab-list",
  standalone: true,
  imports: [RouterLink],
  template: `<section>
    <h2>Directory</h2>
    {{ status }}
    @for (s of rows; track s.studentId) {
      <div class="item">
        <a [routerLink]="['/students', s.studentId]">{{ s.studentName }}</a
        ><b>{{ s.department }}</b>
      </div>
    }
  </section>`,
})
class ListPage {
  rows: Student[] = [];
  status = "Loading…";
  http = inject(HttpClient);
  ngOnInit() {
    this.http.get<Student[]>("/api/students").subscribe({
      next: (rows) => {
        this.rows = rows;
        this.status = rows.length ? "" : "No records yet";
      },
      error: () => (this.status = "Cannot load students. Check the API."),
    });
  }
}
@Component({
  selector: "lab-detail",
  standalone: true,
  imports: [],
  template: `<section>
    {{ status }}
    @if (row) {
      <small>Student #{{ row.studentId }}</small>
      <h2>{{ row.studentName }}</h2>
      {{ row.email }} · {{ row.department }} · {{ row.marks }}/100
    }
  </section>`,
})
class Detail {
  row?: Student;
  status = "Loading…";
  route = inject(ActivatedRoute);
  http = inject(HttpClient);
  ngOnInit() {
    this.http
      .get<Student>("/api/students/" + this.route.snapshot.paramMap.get("id"))
      .subscribe({
        next: (s) => {
          this.row = s;
          this.status = "";
        },
        error: () => (this.status = "Student unavailable"),
      });
  }
}
@Component({
  selector: "lab-add",
  standalone: true,
  imports: [FormsModule],
  template: `<section>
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
    {{ message }}
  </section>`,
})
class Add {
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
}
@Component({
  selector: "portal-root",
  standalone: true,
  imports: [RouterLink, RouterOutlet],
  template: `<main>
    <header>Student Portal <small>WTN · Day 31</small></header>
    <h1>Student records</h1>
    <nav>
      <a routerLink="/home">Home</a><a routerLink="/students">Students</a
      ><a routerLink="/add-student">Add student</a>
    </nav>
    <router-outlet />
  </main>`,
})
class App {}

bootstrapApplication(App, {
  providers: [
    provideHttpClient(),
    provideRouter([
      { path: "", redirectTo: "home", pathMatch: "full" },
      { path: "home", component: Home },
      { path: "students", component: ListPage },
      { path: "students/:id", component: Detail },
      { path: "add-student", component: Add },
    ]),
  ],
}).catch(console.error);
