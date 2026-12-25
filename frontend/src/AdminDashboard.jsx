export default function AdminDashboard({ requests, books, user, busy, run }) {
  const titles = new Map(books.map(book => [book.id, book.title]));
  return (
    <section>
      <h2>{user.librarian ? "Borrow requests" : "My loans"}</h2>
      {!requests.length ? <p>No requests yet.</p> : (
        <div className="table-container">
          <table>
            <thead><tr>
              <th>Book</th><th>Reader</th><th>Status</th><th>Borrowed</th><th>Returned</th>
              {user.librarian && <th>Action</th>}
            </tr></thead>
            <tbody>
              {[...requests].sort((a,b) => b.id - a.id).map(r => (
                <tr key={r.id}>
                  <td>{titles.get(r.bookId)}</td><td>#{r.readerId}</td>
                  <td><span className={"status " + r.status}>{r.status}</span></td><td>{r.borrowDate || "—"}</td><td>{r.returnDate || "—"}</td>
                  {user.librarian && <td>
                    {r.status === "REQUESTED" && <button disabled={busy}
                      onClick={() => run("/borrow/approve/" + r.id, "PUT")}>Approve</button>}
                    {r.status === "APPROVED" && <button disabled={busy}
                      onClick={() => run("/borrow/return/" + r.id, "PUT")}>Return</button>}
                  </td>}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
