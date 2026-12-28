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
import { provideAnimations } from "@angular/platform-browser/animations";
import {
  MatDialog,
  MatDialogModule,
  MAT_DIALOG_DATA,
} from "@angular/material/dialog";
import { MatToolbarModule } from "@angular/material/toolbar";
import { MatSidenavModule } from "@angular/material/sidenav";
import { MatTableModule, MatTableDataSource } from "@angular/material/table";
import { MatPaginator, MatPaginatorModule } from "@angular/material/paginator";
import { MatSort, MatSortModule } from "@angular/material/sort";
import { MatFormFieldModule } from "@angular/material/form-field";
import { MatInputModule } from "@angular/material/input";
import { MatButtonModule } from "@angular/material/button";
@Component({
  selector: "lab-editor",
  standalone: true,
  imports: [
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    FormsModule,
  ],
  template: `<h2 mat-dialog-title>
      {{ student.studentId ? "Edit student" : "New student" }}
    </h2>
    @if (removing) {
      <mat-dialog-content>Delete {{ student.studentName }}?</mat-dialog-content
      ><mat-dialog-actions
        ><button mat-button mat-dialog-close>Cancel</button
        ><button mat-button [mat-dialog-close]="true">
          Confirm delete
        </button></mat-dialog-actions
      >
    } @else {
      <form #f="ngForm">
        <mat-dialog-content
          ><mat-form-field
            ><mat-label>Student name</mat-label
            ><input
              matInput
              name="studentName"
              type="text"
              required
              minlength="2"
              pattern=".*[a-zA-Z].*"
              [(ngModel)]="student.studentName" /></mat-form-field
          ><mat-form-field
            ><mat-label>Department</mat-label
            ><input
              matInput
              name="department"
              type="text"
              required
              pattern="[A-Za-z ]{2,20}"
              [(ngModel)]="student.department" /></mat-form-field
          ><mat-form-field
            ><mat-label>Email</mat-label
            ><input
              matInput
              name="email"
              type="email"
              required
              email
              [(ngModel)]="student.email" /></mat-form-field
          ><mat-form-field
            ><mat-label>Marks</mat-label
            ><input
              matInput
              name="marks"
              type="number"
              required
              min="0"
              max="100"
              [(ngModel)]="
                student.marks
              " /></mat-form-field></mat-dialog-content
        ><mat-dialog-actions
          ><button mat-button mat-dialog-close>Cancel</button
          ><button
            mat-flat-button
            [disabled]="f.invalid"
            [mat-dialog-close]="student"
          >
            Save
          </button></mat-dialog-actions
        >
      </form>
    }`,
})
class Editor {
  payload = inject(MAT_DIALOG_DATA);
  student: Student = { ...this.payload.student };
  removing = this.payload.removing;
}
@Component({
  selector: "portal-root",
  standalone: true,
  imports: [
    MatToolbarModule,
    MatSidenavModule,
    MatButtonModule,
    MatTableModule,
    MatSortModule,
    MatPaginatorModule,
    MatFormFieldModule,
    MatInputModule,
    MatDialogModule,
  ],
  template: `<main>
    <header>Student Portal <small>WTN · Day 33</small></header>
    <h1>Academic dashboard</h1>
    <mat-toolbar
      ><button mat-button (click)="drawer.toggle()">Menu</button>Student
      records<span style="flex:1"></span
      ><button mat-flat-button (click)="open()">
        Add student
      </button></mat-toolbar
    >
    <mat-sidenav-container
      ><mat-sidenav #drawer mode="over"
        ><div style="padding:24px">
          <h2>Directory</h2>
          <p>{{ source.data.length }} enrolled</p>
          <button mat-button (click)="refresh(); drawer.close()">
            Refresh
          </button>
        </div></mat-sidenav
      ><mat-sidenav-content
        ><div style="padding:16px">
          <mat-form-field
            ><mat-label>Search students</mat-label
            ><input matInput (input)="filter($event)"
          /></mat-form-field>
          <p>{{ status }}</p>
          <div style="overflow:auto">
            <table mat-table [dataSource]="source" matSort>
              @for (col of fields; track col.key) {
                <ng-container [matColumnDef]="col.key"
                  ><th mat-header-cell *matHeaderCellDef mat-sort-header>
                    {{ col.title }}
                  </th>
                  <td mat-cell *matCellDef="let row">
                    {{ row[col.key] }}
                  </td></ng-container
                >
              }
              <ng-container matColumnDef="actions"
                ><th mat-header-cell *matHeaderCellDef>Actions</th>
                <td mat-cell *matCellDef="let row">
                  <button mat-button (click)="open(row)">Edit</button
                  ><button mat-button (click)="open(row, true)">Delete</button>
                </td></ng-container
              >
              <tr mat-header-row *matHeaderRowDef="columns"></tr>
              <tr mat-row *matRowDef="let row; columns: columns"></tr>
            </table>
          </div>
          <mat-paginator
            [pageSize]="5"
            [pageSizeOptions]="[5, 10, 20]"
          /></div></mat-sidenav-content
    ></mat-sidenav-container>
  </main>`,
})
class App {
  fields = [
    { key: "studentName", title: "Name" },
    { key: "department", title: "Department" },
    { key: "email", title: "Email" },
    { key: "marks", title: "Marks" },
  ];
  columns = [...this.fields.map((c) => c.key), "actions"];
  source = new MatTableDataSource<Student>();
  http = inject(HttpClient);
  dialog = inject(MatDialog);
  status = "";
  @ViewChild(MatPaginator) paginator!: MatPaginator;
  @ViewChild(MatSort) sort!: MatSort;
  ngOnInit() {
    this.refresh();
  }
  ngAfterViewInit() {
    this.source.sort = this.sort;
    this.source.paginator = this.paginator;
  }
  filter(e: Event) {
    this.source.filter = (e.target as HTMLInputElement).value
      .trim()
      .toLowerCase();
    this.paginator.firstPage();
  }
  refresh() {
    this.status = "Loading…";
    this.http.get<Student[]>("/api/students").subscribe({
      next: (rows) => {
        this.source.data = rows;
        this.status = rows.length + " students";
      },
      error: () => (this.status = "Cannot load records. Check the API."),
    });
  }
  open(student: Student = empty, removing = false) {
    this.dialog
      .open(Editor, { data: { student, removing }, width: "480px" })
      .afterClosed()
      .subscribe((value) => {
        if (!value) return;
        const id = student.studentId;
        const method = removing ? "DELETE" : id ? "PUT" : "POST";
        this.http
          .request(method, "/api/students" + (id ? "/" + id : ""), {
            body: removing ? null : value,
          })
          .subscribe({
            next: () => this.refresh(),
            error: () =>
              (this.status = "Request failed. Check the record and email."),
          });
      });
  }
}

bootstrapApplication(App, {
  providers: [provideHttpClient(), provideAnimations()],
}).catch(console.error);
