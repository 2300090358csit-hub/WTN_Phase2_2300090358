import React from 'react'

const student = { id: 'ST-001', name: 'Anu Rao', department: 'CSIT', marks: 91 }

function Welcome({ student }) {
  return <main>
    <div className="banner">
      <small>STUDENT HOME</small>
      <h1>Welcome, {student.name.split(' ')[0]}!</h1>
      <p>Here’s your student profile for this semester.</p>
    </div>
    <section className="profile">
      <span className="avatar">AR</span>
      <h2>{student.name}</h2>
      <p>{student.id} · {student.department}</p>
      <hr />
      <small>JAVA PROGRAMMING</small>
      <h2>{student.marks} / 100</h2>
      <progress max="100" value={student.marks} aria-label="Java marks" />
    </section>
  </main>
}

export default function App() {
  return <>
    <header><img src="/book.svg" alt="" />Student Portal <small>WTN / 14</small></header>
    <Welcome student={student} />
    <footer>Student Management System · React and Vite</footer>
  </>
}
