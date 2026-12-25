import { useEffect, useState } from "react";
import AddBook from "./AddBook";
import AdminDashboard from "./AdminDashboard";
import Books from "./Books";
import { changeLibrary, loadLibrary, readerId, sampleLibrary, saveLibrary } from "./demoState";
import "./demo.css";

export default function Demo() {
  const [state, setState] = useState(loadLibrary);
  const [notice, setNotice] = useState("");
  const [error, setError] = useState("");
  const [saved, setSaved] = useState(true);
  const [revision, setRevision] = useState(0);
  const { librarian, books } = state;
  const requests = state.requests.filter(r => librarian || r.readerId === readerId);
  const pending = requests.filter(r => r.status === "REQUESTED").length;
  const active = requests.filter(r => r.status === "APPROVED").length;

  useEffect(() => { setSaved(saveLibrary(state)); }, [state]);

  function chooseRole(next) {
    if (next === librarian) return;
    setState({ ...state, librarian: next });
    setError("");
    setNotice("");
  }

  function reset() {
    setState(sampleLibrary());
    setRevision(n => n + 1);
    setError("");
    setNotice("Sample library restored.");
  }

  function run(path, method, body) {
    try {
      const next = changeLibrary(state, path, body);
      setState(next);
      setError("");
      if (path === "/books") {
        setRevision(n => n + 1);
        setNotice(body.title.trim() + " added to the catalogue.");
      } else if (path === "/borrow/request") {
        setNotice("Request sent. Switch to Librarian to approve it.");
      } else {
        setNotice(path.includes("/approve/") ? "Loan approved. One copy checked out."
          : "Book returned. One copy is available again.");
      }
      return true;
    } catch (e) {
      setError(e.message);
      setNotice("");
      return false;
    }
  }

  const props = { books, requests, user: { id: librarian ? 1 : readerId, librarian }, run };
  const hint = librarian
    ? "Approve requests, record returns or add a book to the catalogue."
    : pending ? "Switch to Librarian to approve your request."
      : "Request a book, then switch to Librarian to approve the loan.";

  return (
    <main className="app demo">
      <header className="header">
        <div>
          <small className="identity">
            <span className="mark" aria-hidden="true"><i/><i/><i/></span>
            INTERACTIVE DEMO
          </small>
          <h1>Library desk</h1>
        </div>
        <div className="role-switch" role="group" aria-label="View as">
          <button aria-pressed={!librarian} onClick={() => chooseRole(false)}>Reader</button>
          <button aria-pressed={librarian} onClick={() => chooseRole(true)}>Librarian</button>
        </div>
      </header>
      <div className="guide">
        <div>
          <strong>{librarian ? "Librarian" : "Reader #" + readerId}</strong>
          <span> · {saved ? "Sample data in this tab" : "Temporary data until refresh"}</span>
          <p role="status">{notice || hint}</p>
        </div>
        <button className="secondary" onClick={reset}>Reset demo</button>
      </div>
      <div className="totals">
        <span><b>{books.length}</b> Titles</span>
        <span><b>{books.reduce((sum, b) => sum + b.quantity, 0)}</b> Available copies</span>
        <span><b>{active}</b> On loan</span>
        <span><b>{pending}</b> Pending</span>
      </div>
      {error && <p role="alert">{error}</p>}
      {librarian && <AdminDashboard {...props} />}
      {librarian && <AddBook {...props} allowCover={false} />}
      <Books key={String(librarian) + revision} {...props} canRequest={!librarian} />
      {!librarian && <AdminDashboard {...props} />}
    </main>
  );
}
