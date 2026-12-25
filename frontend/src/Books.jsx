import { useState } from "react";

export default function Books({ books, requests, user, busy, run, canRequest = true }) {
  const [query, setQuery] = useState("");
  const matches = books.filter(book =>
    [book.title, book.author, book.category].join(" ").toLowerCase().includes(query.trim().toLowerCase())
  );
  return (
    <section className="books-container">
      <div className="header">
        <h2>Catalogue</h2>
        <input type="search" placeholder="Title, author or category" aria-label="Search books"
          value={query} onChange={event => setQuery(event.target.value)} />
      </div>
      {!matches.length && <p>{books.length ? "No matching books." : user.librarian ? "Add your first title above to start the catalogue." : "The librarian hasn’t added any books yet."}</p>}
      <div className="books-grid">
        {matches.map(book => {
          const loan = requests.find(r => r.bookId === book.id && r.readerId === user.id
            && r.status !== "RETURNED");
          return (
            <article className="book-card" key={book.id}>
              {book.imageUrl ? <img src={book.imageUrl} alt="" referrerPolicy="no-referrer" /> :
                <div className={"jacket tone-" + ((book.id - 1) % 4)} aria-hidden="true">
                  <span>{book.title}</span>
                  <em>{book.author}</em>
                </div>}
              <small>{book.category || "General"}</small>
              <h3>{book.title}</h3>
              <p>{book.author}</p>
              <p>Available copies · {book.quantity}</p>
              {canRequest && <button disabled={busy || !!loan || !book.quantity}
                onClick={() => run("/borrow/request", "POST", {bookId: book.id})}>
                {loan ? (loan.status === "REQUESTED" ? "Requested" : "On loan")
                  : book.quantity ? "Request book" : "Unavailable"}
              </button>}
            </article>
          );
        })}
      </div>
    </section>
  );
}
