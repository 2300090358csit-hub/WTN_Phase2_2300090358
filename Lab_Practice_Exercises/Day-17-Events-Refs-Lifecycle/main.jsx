import React, {
  useState,
  useEffect,
  useRef,
  useContext,
  createContext,
} from "react";
import { createRoot } from "react-dom/client";
import "./style.css";

class ClassPreview extends React.Component {
  componentDidMount() {
    console.log("class mounted");
  }
  componentDidUpdate() {
    console.log("class updated");
  }
  componentWillUnmount() {
    console.log("class removed");
  }
  render() {
    return (
      <article>
        <small>Class component</small>
        <h2>{this.props.name}</h2>
      </article>
    );
  }
}
function HookPreview({ name }) {
  useEffect(() => {
    console.log("hook mounted");
    return () => console.log("hook removed");
  }, []);
  useEffect(() => console.log("hook value", name), [name]);
  return (
    <article>
      <small>Function component</small>
      <h2>{name}</h2>
    </article>
  );
}
function App() {
  const input = useRef(null),
    [name, setName] = useState("Anu Rao"),
    [length, setLength] = useState(0),
    [visible, toggle] = useState(true);
  return (
    <>
      <section>
        <form
          onSubmit={(e) => {
            e.preventDefault();
            setName(input.current.value.trim() || "Unnamed");
          }}
        >
          <label>
            Student name
            <input
              required
              ref={input}
              onChange={(e) => setLength(e.target.value.length)}
            />
          </label>
          <p>{length} characters</p>
          <button>Apply name</button>
          <button
            type="button"
            className="alt"
            onClick={() => input.current.focus()}
          >
            Focus input
          </button>
          <button
            type="button"
            className="alt"
            onClick={() => toggle(!visible)}
          >
            {visible ? "Hide" : "Show"} previews
          </button>
        </form>
      </section>
      {visible && (
        <div className="grid">
          <ClassPreview name={name} />
          <HookPreview name={name} />
        </div>
      )}
      <footer>
        Open the console to compare mount, update and cleanup events.
      </footer>
    </>
  );
}
createRoot(document.getElementById("root")).render(
  <main>
    <header>
      Student Portal <small>WTN · Day 17</small>
    </header>
    <h1>Events & lifecycle</h1>
    <App />
  </main>,
);
