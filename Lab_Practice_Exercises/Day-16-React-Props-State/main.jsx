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

function StudentCard({ id, name, department, marks }) {
  return (
    <div className="item">
      <strong>{name}</strong>#{id} · {department}
      <b>{marks}/100</b>
    </div>
  );
}
function App() {
  const [count, setCount] = useState(0),
    [query, search] = useState(""),
    [marks, setMarks] = useState(["75", "80", "85"]);
  const valid = marks.every((x) => x !== "" && +x >= 0 && +x <= 100);
  const total = marks.reduce((sum, m) => sum + Number(m), 0);
  const matches = students.filter((s) =>
    s.name.toLowerCase().includes(query.toLowerCase()),
  );
  return (
    <div className="grid">
      <section>
        <h2>Marks calculator</h2>
        {marks.map((x, i) => (
          <label key={i}>
            Subject {i + 1}
            <input
              type="number"
              min="0"
              max="100"
              value={x}
              onChange={(e) =>
                setMarks(marks.map((v, j) => (j === i ? e.target.value : v)))
              }
            />
          </label>
        ))}
        <output>
          {valid
            ? "Total " +
              total +
              " / 300 · Average " +
              (total / 3).toFixed(2) +
              " · " +
              (marks.every((m) => m >= 40) ? "Pass" : "Fail")
            : "Enter all three marks from 0 to 100."}
        </output>
        <p>Pass with 40 or more in each subject.</p>
      </section>
      <div>
        <section>
          <h2>Find a student</h2>
          <input
            aria-label="Search"
            placeholder="Search by name"
            value={query}
            onChange={(e) => search(e.target.value)}
          />
          {matches.map((s) => (
            <StudentCard key={s.id} {...s} />
          ))}
          {!matches.length && <p>No match</p>}
        </section>
        <section className="hero">
          <small>Practice counter</small>
          <span className="num">{count}</span>
          <button onClick={() => setCount(count - 1)}>−</button>
          <button onClick={() => setCount(count + 1)}>+</button>
          <button className="alt" onClick={() => setCount(0)}>
            Reset
          </button>
        </section>
      </div>
    </div>
  );
}
createRoot(document.getElementById("root")).render(
  <main>
    <header>
      Student Portal <small>WTN · Day 16</small>
    </header>
    <h1>Marks & student search</h1>
    <App />
  </main>,
);
