import { useState } from "react";
import { api } from "./api";

export default function Login({ setUser }) {
  const [registering, setRegistering] = useState(false);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    const body = Object.fromEntries(new FormData(event.currentTarget));
    setBusy(true);
    try {
      setUser(await api(registering ? "/readers/register" : "/readers/login", "POST", body));
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="login">
      <small className="identity"><span className="mark" aria-hidden="true"><i/><i/><i/></span>LIBRARY DESK</small>
      <h1>{registering ? "Create an account" : "Sign in"}</h1>
      <p>Local demo · The first account manages the catalogue. Later accounts are readers.</p>
      <form onSubmit={submit}>
        {registering && <label>Name<input name="name" required maxLength="80" /></label>}
        <label>Email<input type="email" name="email" maxLength="255" required /></label>
        <label>Password<input type="password" name="password" minLength="8" required
          autoComplete={registering ? "new-password" : "current-password"} /></label>
        {error && <p role="alert">{error}</p>}
        <button disabled={busy}>{registering ? "Register" : "Sign in"}</button>
        <button type="button" className="secondary" onClick={() => {
          setRegistering(!registering);
          setError("");
        }}>{registering ? "Back to sign in" : "Create an account"}</button>
      </form>
    </main>
  );
}
