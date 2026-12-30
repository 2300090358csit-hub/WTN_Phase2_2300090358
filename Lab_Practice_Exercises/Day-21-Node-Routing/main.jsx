import React, {
  useState,
  useEffect,
  useRef,
  useContext,
  createContext,
} from "react";
import { createRoot } from "react-dom/client";
import "./style.css";
import {
  BrowserRouter,
  Routes,
  Route,
  NavLink,
  Outlet,
  Navigate,
  useParams,
} from "react-router-dom";

function Directory() {
  const [rows, set] = useState([]),
    [error, fail] = useState("");
  useEffect(() => {
    fetch("/api/students")
      .then((r) => r.json())
      .then(set)
      .catch(() => fail("Start the Node server."));
  }, []);
  return (
    <div className="grid">
      <section>
        <h2>Directory</h2>
        {error}
        {rows.map((s) => (
          <div className="item" key={s.id}>
            <NavLink to={String(s.id)}>{s.name}</NavLink>
          </div>
        ))}
      </section>
      <Outlet />
    </div>
  );
}
function Detail() {
  const { id } = useParams();
  const [s, set] = useState(null);
  useEffect(() => {
    let active = true;
    set(null);
    fetch("/api/students/" + id)
      .then((r) => r.json())
      .then((x) => {
        if (active) set(x);
      })
      .catch(() => {
        if (active) set({ error: "Server unavailable" });
      });
    return () => {
      active = false;
    };
  }, [id]);
  return (
    <section key={id} className="hero slide">
      {!s
        ? "Loading…"
        : s.error || (
            <>
              <small>Student #{id}</small>
              <h2>{s.name}</h2>
              <p>
                {s.department} · {s.marks} / 100
              </p>
            </>
          )}
    </section>
  );
}
function App() {
  return (
    <BrowserRouter>
      <nav>
        <NavLink to="/students">Students</NavLink>
      </nav>
      <Routes>
        <Route path="/" element={<Navigate to="/students" />} />
        <Route path="/students" element={<Directory />}>
          <Route index element={<section>Select a student</section>} />
          <Route path=":id" element={<Detail />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}
createRoot(document.getElementById("root")).render(
  <main>
    <header>
      Student Portal <small>WTN · Day 21</small>
    </header>
    <h1>Student records</h1>
    <App />
  </main>,
);
