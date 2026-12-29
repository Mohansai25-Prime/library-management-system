# Library Management System

[![Library desk checks](https://github.com/Mohansai25-Prime/library-management-system/actions/workflows/check.yml/badge.svg?branch=main)](https://github.com/Mohansai25-Prime/library-management-system/actions/workflows/check.yml)

I built this lending application during my Java full-stack internship at Alpha Innovation. Readers search the catalogue and track their loans. Librarians add books, approve requests and record returns.

**Java 17 · Spring Boot · Spring Data JPA · React · Vite · H2 or MySQL**

**[Live demo](https://mohansai25-prime.github.io/library-management-system/)** · [Try the demo](#try-the-demo) · [Run locally](#run-locally) · [Browse the API](https://github.com/Mohansai25-Prime/library-management-system/tree/main/src/main/java/com/library/librarymanagement/controller)

The **GitHub Pages demo** uses sample data in your browser tab. Switch roles without signing up. The **full application** uses separate accounts, a Spring Boot API and a database. The screenshots below show the full application.

[![Librarian dashboard with four titles and one active loan](library.png)](https://mohansai25-prime.github.io/library-management-system/)

<details>
<summary>Preview the reader view on a phone</summary>

<img src="mobile-library.png" width="310" alt="Reader catalogue and loan status on a phone">

</details>

## Try the demo

1. Open the [demo](https://mohansai25-prime.github.io/library-management-system/). If you have used it before, select **Reset demo** to restore the sample books and loans.
2. As **Reader**, search for *The Odyssey* and select **Request book**. The single copy stays available until approval.
3. Switch to **Librarian**. Under **Borrow requests**, find *The Odyssey* and select **Approve**. The available count drops to zero.
4. Select **Return** on the same row. Switch back to **Reader** to see one available copy and the return date under **My loans**.

The demo saves changes in session storage when available. Refreshing the tab keeps your changes. Closing the tab ends the demo session.

## How a loan works

| Action | Status | Copies available |
| --- | --- | --- |
| Request | `REQUESTED` | Unchanged |
| Approve | `APPROVED` | Down by one |
| Return | `RETURNED` | Up by one |

The [Spring Boot loan controller](src/main/java/com/library/librarymanagement/controller/BorrowController.java) locks the book while it checks and saves a request. A second request for the same reader and book returns HTTP 409 while the first is pending or approved. After a return, the reader can borrow the book again.

Approval and return require a librarian account. Each action updates the loan and the available count in one transaction. If two readers compete for the last copy, only one approval succeeds. Repeating a return cannot add an extra copy.

### Editing the catalogue

- Add a title with 1 to 9,999 whole copies. An existing title may have zero available copies. The limit includes copies on loan.
- For `PUT /books/{id}`, include the latest book `version`. A stale version returns HTTP 409. Changing the available count of a title with loan history requires the current version.
- A book with loan history cannot be deleted. A deletion and a new loan request for the same book cannot both succeed.
- If another tab signs in with a different account, the API rejects actions from the old dashboard. The dashboard returns to the sign-in screen.

## Run locally

These commands use Git, npm and Node.js 22.x (22.12 or later). For the full app, also install JDK 17 or 21 and Maven 3.9. H2 is included.

```bash
git clone https://github.com/Mohansai25-Prime/library-management-system.git
cd library-management-system
npm --prefix frontend install
```

### Sample data only

From the repository root, run `npm --prefix frontend run dev -- --mode demo`. Open `http://127.0.0.1:5173/`. This mode runs without Java or MySQL. Stop it with Ctrl+C before starting the full app on the same port.

### Full application

Start the API from the repository root in one terminal.

```bash
mvn spring-boot:run
```

In a second terminal, open the same repository root and start React.

```bash
npm --prefix frontend run dev
```

Open `http://127.0.0.1:5173/`. Vite forwards requests from `/api` to Spring Boot on port 8080.

1. Select **Create an account**. The first account in an empty database becomes the librarian. Use fictional details and a test password of at least eight characters.
2. Open **Add a book** and enter *The Odyssey* by Homer with one copy.
3. Open the app in a private window or a second browser to keep the sessions separate. Register a reader with a different email and request the book.
4. In the librarian window, select **Refresh**, then **Approve**. Record the return with **Return**. Refresh the reader window to check the loan history and restored copy.

## Storage

The default in-memory H2 database resets when the Java process stops. For persistent storage, create a dedicated MySQL database and set the following environment variables in the shell that starts Maven.

- `LIBRARY_DB_URL` sets the database address. For a local database named `library_db`, use `jdbc:mysql://localhost:3306/library_db`.
- `LIBRARY_DB_USER` identifies the MySQL user with access to that database.
- `LIBRARY_DB_PASSWORD` supplies that user’s password.

Keep credentials outside the repository. The first-account setup and automatic schema updates are intended for a single development instance.

## Code and tests

Run `mvn test` and `npm --prefix frontend run build` from the repository root. The [GitHub Actions workflow](https://github.com/Mohansai25-Prime/library-management-system/actions/workflows/check.yml) also runs Chrome tests for the full app and the demo. Both jobs must pass before the demo is published to GitHub Pages.

- [React components](https://github.com/Mohansai25-Prime/library-management-system/tree/main/frontend/src) render the catalogue, loan history and librarian controls. [Demo state](frontend/src/demoState.js) handles the sample library.
- [Loan integration tests](src/test/java/com/library/librarymanagement/LibraryFlowTest.java) check permissions, duplicate requests, repeated returns and inventory.
- [Concurrency tests](src/test/java/com/library/librarymanagement/BorrowConcurrencyTest.java) cover competing approvals, deletion during borrowing, stale inventory edits and account changes.
- [Full-app browser tests](loans.cjs) use separate reader and librarian sessions. [Demo browser tests](demo.cjs) check both roles, refresh and reset on desktop and mobile.
