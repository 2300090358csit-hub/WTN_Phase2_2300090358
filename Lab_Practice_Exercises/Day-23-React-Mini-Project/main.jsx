import React, {
  useState,
  useEffect,
  useRef,
  useContext,
  createContext,
} from "react";
import { createRoot } from "react-dom/client";
import "./style.css";

const empty = { studentName: "", department: "CSIT", email: "", marks: "" };
async function api(path = "", method = "GET", body) {
  const r = await fetch("/api/students" + path, {
    method,
    headers: { "Content-Type": "application/json" },
    body: body && JSON.stringify(body),
  });
  if (!r.ok)
    throw Error(
      "Request failed (" +
        r.status +
        "). Check the API, fields and email uniqueness.",
    );
  return r.status === 204 ? null : r.json();
}
function App() {
  const [rows, set] = useState([]),
    [item, edit] = useState(empty),
    [q, search] = useState(""),
    [busy, load] = useState(false),
    [error, fail] = useState("");
  async function refresh(action) {
    load(true);
    fail("");
    try {
      if (action) {
        await action();
        edit(empty);
      }
      set(await api());
    } catch (e) {
      fail(e.message);
    } finally {
      load(false);
    }
  }
  useEffect(() => {
    refresh();
  }, []);
  const list = rows.filter((s) =>
    (s.studentName + " " + s.department + " " + s.email)
      .toLowerCase()
      .includes(q.toLowerCase()),
  );
  const id = item.studentId;
  return (
    <>
      <section className="hero">
        <small>Class snapshot</small>
        <h2>
          {rows.length} students · Average{" "}
          {rows.length
            ? (rows.reduce((s, r) => s + r.marks, 0) / rows.length).toFixed(1)
            : "—"}
        </h2>
      </section>
      {busy && <p>Loading…</p>}
      {error && (
        <p role="alert">
          {error} <button onClick={() => refresh()}>Retry</button>
        </p>
      )}
      <div className="grid">
        <section>
          <h2>{id ? "Edit student" : "Register student"}</h2>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              refresh(() =>
                api(id ? "/" + id : "", id ? "PUT" : "POST", {
                  ...item,
                  marks: Number(item.marks),
                }),
              );
            }}
          >
            {Object.keys(empty).map((k) => (
              <label key={k}>
                {k === "studentName" ? "Student name" : k}
                <input
                  required
                  name={k}
                  type={
                    k === "email" ? "email" : k === "marks" ? "number" : "text"
                  }
                  min="0"
                  max="100"
                  value={item[k]}
                  onChange={(e) => edit({ ...item, [k]: e.target.value })}
                />
              </label>
            ))}
            <button disabled={busy}>{id ? "Save changes" : "Register"}</button>
            {id && (
              <button className="alt" type="button" onClick={() => edit(empty)}>
                Cancel
              </button>
            )}
          </form>
        </section>
        <section>
          <h2>Directory · {list.length}</h2>
          <input
            aria-label="Search"
            placeholder="Search name, email or department"
            value={q}
            onChange={(e) => search(e.target.value)}
          />
          {list.map((s) => (
            <div className="item" key={s.studentId}>
              <strong>{s.studentName}</strong>
              <b>{s.marks}/100</b>
              <div style={{ width: "100%" }}>
                {s.department} · {s.email}
              </div>
              <button className="alt" onClick={() => edit(s)}>
                Edit
              </button>
              <button
                className="danger"
                disabled={busy}
                onClick={() => {
                  if (confirm("Delete " + s.studentName + "?"))
                    refresh(() => api("/" + s.studentId, "DELETE"));
                }}
              >
                Delete
              </button>
            </div>
          ))}
          {!busy && !list.length && <p>No matching students</p>}
        </section>
      </div>
    </>
  );
}
createRoot(document.getElementById("root")).render(
  <main>
    <header>
      Student Portal <small>WTN · Day 23</small>
    </header>
    <h1>Student management</h1>
    <App />
  </main>,
);
