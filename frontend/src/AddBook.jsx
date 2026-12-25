export default function AddBook({ run, busy, allowCover = true }) {
  async function addBook(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const book = Object.fromEntries(new FormData(form));
    book.quantity = Number(book.quantity);
    if (await run("/books", "POST", book)) form.reset();
  }

  return (
    <details className="add-book">
      <summary>Add a book</summary>
      <form onSubmit={addBook}>
        <label>Title<input name="title" required /></label>
        <label>Author<input name="author" required /></label>
        <label>Category<input name="category" /></label>
        <label>Copies<input type="number" min="1" name="quantity" defaultValue="1" required /></label>
        {allowCover && <label>Cover URL (optional)<input type="url" name="imageUrl" maxLength="255" /></label>}
        <button disabled={busy}>Add book</button>
      </form>
    </details>
  );
}
