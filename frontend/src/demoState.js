// The public demo has no server connection. One tab holds one sample library.
const key = "library-desk.demo.v1";
export const readerId = 2;

function date(daysAgo = 0) {
  const day = new Date();
  day.setDate(day.getDate() - daysAgo);
  return [day.getFullYear(), String(day.getMonth() + 1).padStart(2, "0"),
    String(day.getDate()).padStart(2, "0")].join("-");
}

export function sampleLibrary() {
  return {
    librarian: false,
    books: [
      { id: 1, title: "The Odyssey", author: "Homer", category: "Classics", quantity: 1 },
      { id: 2, title: "The Time Machine", author: "H. G. Wells", category: "Science fiction", quantity: 2 },
      { id: 3, title: "Pride and Prejudice", author: "Jane Austen", category: "Fiction", quantity: 2 },
      { id: 4, title: "The Secret Garden", author: "Frances H. Burnett", category: "Adventure", quantity: 4 }
    ],
    requests: [
      { id: 1, bookId: 3, readerId, status: "RETURNED", borrowDate: date(14), returnDate: date(8) },
      { id: 2, bookId: 2, readerId, status: "APPROVED", borrowDate: date(4) },
      { id: 3, bookId: 4, readerId: 3, status: "REQUESTED" }
    ]
  };
}

// Recover from incomplete saves instead of rendering broken book or loan rows.
function validLibrary(state) {
  if (typeof state?.librarian !== "boolean" || !Array.isArray(state.books)
      || !Array.isArray(state.requests)) return false;
  const id = value => Number.isSafeInteger(value) && value > 0;
  const books = new Set();
  const loans = new Set();
  for (const b of state.books) {
    if (!id(b?.id) || books.has(b.id) || ![b.title, b.author, b.category].every(v => typeof v === "string")
        || !Number.isSafeInteger(b.quantity) || b.quantity < 0 || b.quantity > 9999) return false;
    books.add(b.id);
  }
  for (const r of state.requests) {
    if (!id(r?.id) || loans.has(r.id) || !id(r.readerId) || !books.has(r.bookId)
        || !["REQUESTED", "APPROVED", "RETURNED"].includes(r.status)
        || ![r.borrowDate, r.returnDate].every(v => v == null || typeof v === "string")) return false;
    loans.add(r.id);
  }
  return true;
}

function nextId(rows) {
  return rows.reduce((max, row) => Math.max(max, row.id), 0) + 1;
}

export function loadLibrary() {
  try {
    const state = JSON.parse(sessionStorage.getItem(key));
    if (validLibrary(state)) return state;
  } catch { /* Storage may be unavailable in private browsing. */ }
  return sampleLibrary();
}

export function saveLibrary(state) {
  try {
    sessionStorage.setItem(key, JSON.stringify(state));
    return true;
  } catch {
    return false;
  }
}

// Use the same commands as the full app's catalogue, book form and loan table.
export function changeLibrary(state, path, body) {
  const { books, requests, librarian } = state;
  if (path === "/borrow/request" && !librarian) {
    const book = books.find(b => b.id === body.bookId);
    if (!book?.quantity) throw new Error("No copies are available.");
    if (requests.some(r => r.bookId === book.id && r.readerId === readerId && r.status !== "RETURNED")) {
      throw new Error("You already have a request or loan for this title.");
    }
    const loan = { id: nextId(requests), bookId: book.id, readerId, status: "REQUESTED" };
    return { ...state, requests: [...requests, loan] };
  }

  if (!librarian) throw new Error("Switch to Librarian to manage loans.");
  if (path === "/books") {
    const title = body.title.trim();
    const author = body.author.trim();
    const category = body.category.trim() || "General";
    if (!title || !author) throw new Error("Enter a title and author.");
    if (!Number.isSafeInteger(body.quantity) || body.quantity < 1 || body.quantity > 9999) {
      throw new Error("Enter between 1 and 9,999 copies.");
    }
    const book = { id: nextId(books), title, author, category, quantity: body.quantity };
    return { ...state, books: [...books, book] };
  }

  const match = path.match(/^\/borrow\/(approve|return)\/(\d+)$/);
  if (!match) throw new Error("Unknown loan action.");
  const approve = match[1] === "approve";
  const loan = requests.find(r => r.id === Number(match[2]));
  if (loan?.status !== (approve ? "REQUESTED" : "APPROVED")) {
    throw new Error("This loan has already changed.");
  }
  const book = books.find(b => b.id === loan.bookId);
  if (approve && requests.some(r => r.bookId === loan.bookId && r.readerId === loan.readerId
      && r.status === "APPROVED")) {
    throw new Error("This reader already has a copy of this book.");
  }
  if (approve && !book.quantity) throw new Error("All copies are on loan.");
  const change = approve ? { status: "APPROVED", borrowDate: date() }
    : { status: "RETURNED", returnDate: date() };
  return {
    ...state,
    books: books.map(b => b === book ? { ...b, quantity: b.quantity + (approve ? -1 : 1) } : b),
    requests: requests.map(r => r === loan ? { ...r, ...change } : r)
  };
}
