import React, {
  useState,
  useEffect,
  useRef,
  useContext,
  createContext,
} from "react";
import { createRoot } from "react-dom/client";
import "./style.css";

function RegistrationForm({ onSave }) {
  const [name, setName] = useState(""),
    [department, setDept] = useState("CSIT"),
    [error, setError] = useState("");
  const roll = useRef(null);
  function submit(e) {
    e.preventDefault();
    const values = Object.fromEntries(new FormData(e.currentTarget));
    if (!name.trim() || !values.gender || !department)
      return setError("All fields are required.");
    if (!/^[A-Z0-9]{4,12}$/i.test(roll.current.value))
      return setError("Roll number must contain 4–12 letters or digits.");
    if (!/^[^@ ]+@[^@ ]+[.][^@ ]+$/.test(values.email))
      return setError("Enter a valid email.");
    setError("");
    onSave({ ...values, name: name.trim() });
  }
  return (
    <section>
      <form noValidate onSubmit={submit}>
        <label>
          Student name
          <input
            name="name"
            required
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
        </label>
        <label>
          Roll number
          <input name="roll" required ref={roll} />
        </label>
        <label>
          Email
          <input name="email" type="email" required />
        </label>
        <label>
          Department
          <select
            name="department"
            value={department}
            onChange={(e) => setDept(e.target.value)}
          >
            <option>CSIT</option>
            <option>ECE</option>
            <option>IT</option>
          </select>
        </label>
        <label>
          Gender
          <select required name="gender">
            <option value="">Choose</option>
            <option>Female</option>
            <option>Male</option>
            <option>Other</option>
            <option>Prefer not to say</option>
          </select>
        </label>
        {error && <p role="alert">{error}</p>}
        <button>Register</button>
      </form>
    </section>
  );
}
function App() {
  const [saved, setSaved] = useState(null);
  return (
    <div className="grid">
      <RegistrationForm onSave={setSaved} />
      <section className="hero">
        <small>Submission</small>
        {saved ? (
          Object.entries(saved).map(([k, v]) => (
            <p key={k}>
              {k} · {v}
            </p>
          ))
        ) : (
          <p>Your submitted details will appear here.</p>
        )}
      </section>
    </div>
  );
}
createRoot(document.getElementById("root")).render(
  <main>
    <header>
      Student Portal <small>WTN · Day 18</small>
    </header>
    <h1>Student registration</h1>
    <App />
  </main>,
);
