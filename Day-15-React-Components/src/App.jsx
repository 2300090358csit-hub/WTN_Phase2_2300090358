import React, { useState } from 'react'

const students = [
  { id: 'ST-001', name: 'Anu Rao', department: 'CSIT', marks: 91 },
  { id: 'ST-002', name: 'Kiran Shah', department: 'CSE', marks: 85 },
  { id: 'ST-003', name: 'Meera Das', department: 'ECE', marks: 93 },
  { id: 'ST-004', name: 'Ravi Kumar', department: 'IT', marks: 78 },
  { id: 'ST-005', name: 'Sara Ali', department: 'CSIT', marks: 88 }
]

function Header() {
  return <header><img src="/book.svg" alt="" />Student Portal <small>WTN / 15</small></header>
}

function StudentCard({ student, active, select }) {
  return <button aria-pressed={active} onClick={() => select(student)}>
    <span className="avatar">{initials(student.name)}</span>
    <span><strong>{student.name}</strong><br />{student.id} · {student.department}</span>
    <b>{student.marks} / 100</b>
  </button>
}

function initials(name) {
  return name.split(' ').map(word => word[0]).join('')
}

function StudentList({ selected, select }) {
  return <section aria-label="Student list">
    {students.map(student => <StudentCard key={student.id} student={student}
      active={selected.id === student.id} select={select} />)}
  </section>
}

function StudentDetails({ student }) {
  return <section className="profile" aria-live="polite">
    <small>STUDENT DETAILS</small>
    <span className="avatar">{initials(student.name)}</span>
    <h2>{student.name}</h2>
    <p>{student.id} · {student.department}</p>
    <hr />
    <small>JAVA PROGRAMMING</small>
    <h2>{student.marks} / 100</h2>
    <progress aria-label="Java marks" max="100" value={student.marks} />
  </section>
}

function Footer() {
  return <footer>Student Management System · {students.length} students</footer>
}

export default function App() {
  const [selected, select] = useState(students[0])
  return <>
    <Header />
    <main>
      <h1>Class directory</h1>
      <p>Select a student to view their profile.</p>
      <div className="grid">
        <StudentList selected={selected} select={select} />
        <StudentDetails student={selected} />
      </div>
    </main>
    <Footer />
  </>
}
