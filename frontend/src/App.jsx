import { useEffect, useState } from "react";
import Login from "./Login";
import Dashboard from "./Dashboard";
import { api } from "./api";

export default function App() {
  const [user, setUser] = useState();
  useEffect(() => {
    api("/readers/me").then(setUser).catch(() => setUser(null));
  }, []);
  if (user === undefined) return <p>Opening the library…</p>;
  if (!user) return <Login setUser={setUser} />;
  return <Dashboard user={user} setUser={setUser} />;
}
