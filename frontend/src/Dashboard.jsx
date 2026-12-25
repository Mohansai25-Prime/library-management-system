import { useEffect, useState } from "react";
import Books from "./Books";
import AddBook from "./AddBook";
import AdminDashboard from "./AdminDashboard";
import { api } from "./api";

export default function Dashboard({ user, setUser }) {
  const [books, setBooks] = useState([]);
  const [requests, setRequests] = useState([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function run(path, method, data) {
    setBusy(true);
    setError("");
    try {
      if (path) await api(path, method, data);
      if (path === "/readers/logout") {
        setUser(null);
        return true;
      }
      const [catalogue, loans] = await Promise.all([api("/books"), api("/borrow/all")]);
      setBooks(catalogue);
      setRequests(loans);
      return true;
    } catch (err) {
      setError(err.message);
      return false;
    } finally {
      setBusy(false);
    }
  }

  useEffect(() => { run(); }, []);
  const props = { books, requests, user, busy, run };

  return (
    <main className="app">
      <header className="header">
        <div>
          <small>{user.librarian ? "LIBRARIAN" : "READER"} · {user.name}</small>
          <h1>Library desk</h1>
        </div>
        <div className="actions">
          <button disabled={busy} onClick={() => run()}>Refresh</button>
          <button className="secondary" onClick={() => run("/readers/logout", "POST")}>Sign out</button>
        </div>
      </header>
      {error && <p role="alert">{error}</p>}
      {user.librarian && <AddBook {...props} />}
      <Books {...props} />
      <AdminDashboard {...props} />
    </main>
  );
}
