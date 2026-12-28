import React, {
  useState,
  useEffect,
  useRef,
  useContext,
  createContext,
} from "react";
import { createRoot } from "react-dom/client";
import "./style.css";

const pages = {
  students: { label: "Students", fields: ["id", "name", "departmentId"] },
  courses: { label: "Courses", fields: ["id", "title"] },
  marks: { label: "Marks", fields: ["id", "studentId", "courseId", "score"] },
  "marks/notifications": { label: "Notifications", fields: [] },
  "marks/mine": { label: "My marks", fields: [] },
  "students/courses": { label: "Course catalog", fields: [] },
};
const labels = {
  id: "Record ID",
  name: "Student name",
  departmentId: "Department ID",
  title: "Course title",
  studentId: "Student ID",
  courseId: "Course ID",
  score: "Score",
};
function App() {
  const [auth, setAuth] = useState(null),
    [tab, setTab] = useState("students"),
    [rows, setRows] = useState([]),
    [notice, setNotice] = useState(""),
    [error, setError] = useState(""),
    [busy, setBusy] = useState(false);
  const student = auth?.role === "STUDENT";
  const menu = student
    ? ["marks/mine", "students/courses"]
    : [
        "students",
        "courses",
        "marks",
        "marks/notifications",
        "students/courses",
      ];
  const form = pages[tab].fields;
  const writable =
    form.length > 0 &&
    (auth?.role === "ADMIN" ||
      (auth?.role === "FACULTY" && tab !== "students"));
  function logout() {
    setAuth(null);
    setRows([]);
    setError("");
    setNotice("");
  }
  async function call(path, token, body) {
    const res = await fetch("/api/" + path, {
      method: body ? "POST" : "GET",
      headers: {
        "Content-Type": "application/json",
        ...(token ? { Authorization: "Bearer " + token } : {}),
      },
      body: body ? JSON.stringify(body) : undefined,
    });
    if (res.status === 401) {
      logout();
      throw Error(
        path === "login"
          ? "Check your username and password."
          : "Session expired. Please sign in again.",
      );
    }
    if (!res.ok)
      throw Error(
        {
          403: "Permission denied.",
          409: "This ID is already registered.",
          404: "Check the student and course IDs.",
          400: "Check the form values.",
        }[res.status] || "Service unavailable. Try again.",
      );
    return res.json();
  }
  async function run(task) {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await task();
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  async function open(path, key) {
    setTab(path);
    setRows([]);
    const result = await call(path, key);
    setRows(Array.isArray(result) ? result : result.courses);
    if (result.fallback) setNotice(result.message + " Circuit " + result.state);
  }
  function login(e) {
    e.preventDefault();
    const data = Object.fromEntries(new FormData(e.currentTarget));
    run(async () => {
      const session = await call("login", null, data);
      setAuth(session);
      await open(
        session.role === "STUDENT" ? "marks/mine" : "students",
        session.token,
      );
    });
  }
  function add(e) {
    e.preventDefault();
    const target = e.currentTarget;
    const payload = Object.fromEntries(new FormData(target));
    for (const key of form)
      payload[key] = ["name", "title"].includes(key)
        ? payload[key].trim()
        : Number(payload[key]);
    run(async () => {
      await call(tab, auth.token, payload);
      target.reset();
      await open(tab, auth.token);
      setNotice("Saved record #" + payload.id);
    });
  }
  return (
    <>
      {error && <p role="alert">{error}</p>}
      {!auth ? (
        <div className="grid">
          <section className="hero">
            <small>Campus records</small>
            <h2>One place for courses and results</h2>
            <p>
              Use your assigned account to view marks or manage academic
              records.
            </p>
          </section>
          <section>
            <h2>Sign in</h2>
            <form onSubmit={login}>
              <label>
                Username
                <input name="username" required autoComplete="username" />
              </label>
              <label>
                Password
                <input
                  type="password"
                  name="password"
                  autoComplete="current-password"
                  required
                />
              </label>
              <button disabled={busy}>Sign in</button>
            </form>
          </section>
        </div>
      ) : (
        <>
          <div className="row">
            <small>{auth.role} dashboard</small>
            <button className="alt" onClick={logout} disabled={busy}>
              Sign out
            </button>
          </div>
          <nav>
            {menu.map((key) => (
              <button
                key={key}
                disabled={busy}
                className={tab === key ? "" : "alt"}
                onClick={() => run(() => open(key, auth.token))}
              >
                {pages[key].label}
              </button>
            ))}
          </nav>
          {notice && <output>{notice}</output>}
          <div className="grid">
            {writable && (
              <section>
                <h2>
                  {tab === "students"
                    ? "Register student"
                    : tab === "courses"
                      ? "Create course"
                      : "Record marks"}
                </h2>
                <form key={tab} onSubmit={add}>
                  {form.map((k) => (
                    <label key={k}>
                      {labels[k]}
                      <input
                        required
                        name={k}
                        type={["name", "title"].includes(k) ? "text" : "number"}
                        min={k === "score" ? 0 : 1}
                        max={k === "score" ? 100 : 999999999}
                        maxLength={150}
                      />
                    </label>
                  ))}
                  <button disabled={busy}>Save</button>
                </form>
              </section>
            )}
            <section>
              <div className="row">
                <h2>{pages[tab].label}</h2>
                <button
                  className="alt"
                  disabled={busy}
                  onClick={() => run(() => open(tab, auth.token))}
                >
                  Refresh
                </button>
              </div>
              {busy ? (
                <p>Loading…</p>
              ) : !rows.length ? (
                <p>No records to show.</p>
              ) : (
                rows.map((r, i) => (
                  <div className="item" key={i}>
                    {typeof r === "string" ? (
                      r
                    ) : (
                      <>
                        <strong>
                          #{r.id} {r.name || r.title || "Course " + r.courseId}
                        </strong>
                        {r.departmentId && "Department " + r.departmentId}
                        {r.studentId && "Student " + r.studentId}
                        {r.score != null && <b>{r.score} / 100</b>}
                      </>
                    )}
                  </div>
                ))
              )}
            </section>
          </div>
        </>
      )}
    </>
  );
}

createRoot(document.getElementById("root")).render(
  <main>
    <header>
      Student Portal <small>WTN · Capstone</small>
    </header>
    <h1>Campus records</h1>
    <App />
  </main>,
);
