import React, {
  useState,
  useEffect,
  useRef,
  useContext,
  createContext,
} from "react";
import { createRoot } from "react-dom/client";
import "./style.css";
const students = [
  { id: 1, name: "Anu Rao", department: "CSIT", marks: 91 },
  { id: 2, name: "Ravi Kumar", department: "IT", marks: 82 },
  { id: 3, name: "Meera Das", department: "ECE", marks: 94 },
];

function withLogger(Component) {
  return function Logged(props) {
    useEffect(
      () => console.log("Rendered", Component === StudentList ? "StudentList" : "CourseList", props.items.length),
      [props.items],
    );
    return <Component {...props} />;
  };
}
function StudentList({ items }) {
  return (
    <section>
      <h2>Students</h2>
      {items.map((s) => (
        <div className="item" key={s.id}>
          {s.name}
          <b>{s.department}</b>
        </div>
      ))}
    </section>
  );
}
function CourseList({ items }) {
  return (
    <section>
      <h2>Courses</h2>
      {items.map((x) => (
        <div className="item" key={x}>
          {x}
        </div>
      ))}
    </section>
  );
}
const LoggedStudents = withLogger(StudentList),
  LoggedCourses = withLogger(CourseList);
function Filter({ render }) {
  const [q, set] = useState("");
  return (
    <>
      <input
        aria-label="Search"
        placeholder="Search both lists"
        onChange={(e) => set(e.target.value.toLowerCase())}
      />
      {render(q)}
    </>
  );
}
function App() {
  return (
    <Filter
      render={(q) => (
        <div className="grid">
          <LoggedStudents
            items={students.filter((s) => s.name.toLowerCase().includes(q))}
          />
          <LoggedCourses
            items={["Java", "React", "Angular"].filter((x) =>
              x.toLowerCase().includes(q),
            )}
          />
        </div>
      )}
    />
  );
}
createRoot(document.getElementById("root")).render(
  <main>
    <header>
      Student Portal <small>WTN · Day 19</small>
    </header>
    <h1>Course directory</h1>
    <App />
  </main>,
);
