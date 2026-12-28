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

const Auth = createContext(null);
function Protected() {
  return useContext(Auth).user ? (
    <section>
      <h2>Student dashboard</h2>Anu Rao · CSIT · Java 91/100
    </section>
  ) : (
    <Navigate replace to="/" />
  );
}
function App() {
  const [user, set] = useState(null);
  return (
    <Auth.Provider value={{ user, set }}>
      <BrowserRouter>
        <nav>
          {[
            ["/", "Home"],
            ["/student", "Student"],
            ["/courses", "Courses"],
            ["/about", "About"],
          ].map(([url, title]) => (
            <NavLink key={url} to={url}>
              {title}
            </NavLink>
          ))}
        </nav>
        <Routes>
          <Route
            path="/"
            element={
              <section>
                <h2>{user ? "Welcome, " + user : "Student sign-in"}</h2>
                <p>Use the demo session to open the Student tab.</p>
              </section>
            }
          />
          <Route path="/student" element={<Protected />} />
          <Route
            path="/courses"
            element={<section>Java · React · Angular</section>}
          />
          <Route
            path="/about"
            element={
              <section>
                Student Management System · Context and routing lab
              </section>
            }
          />
        </Routes>
        <button onClick={() => set(user ? null : "Anu")}>
          {user ? "Sign out" : "Demo sign in"}
        </button>
      </BrowserRouter>
    </Auth.Provider>
  );
}
createRoot(document.getElementById("root")).render(
  <main>
    <header>
      Student Portal <small>WTN · Day 20</small>
    </header>
    <h1>Student workspace</h1>
    <App />
  </main>,
);
