# Library Management System

[![Library desk checks](https://github.com/Mohansai25-Prime/library-management-system/actions/workflows/check.yml/badge.svg?branch=main)](https://github.com/Mohansai25-Prime/library-management-system/actions/workflows/check.yml)

A Spring Boot API and React app for tracking a library’s available copies and reader loans. I built the project during my Java full-stack internship. The full app runs locally with Spring Boot and either H2 or MySQL.

**Java 17 · Spring Boot · Spring Data JPA · React · Vite · H2 / MySQL**

**[Live demo](https://mohansai25-prime.github.io/library-management-system/)** · [Run the full app locally](#run-locally) · [Browse the API](src/main/java/com/library/librarymanagement/controller)

The GitHub Pages demo runs the React interface with sample data in your browser tab. No account is needed. Your changes survive a refresh. Choose **Reset demo** to restore the sample library.

[![Library desk desktop preview](library.png)](https://mohansai25-prime.github.io/library-management-system/)

<details>
<summary>View the mobile layout</summary>

<img src="mobile-library.png" width="310" alt="Library desk phone preview">

</details>

## Try the demo

1. As **Reader**, search for *The Odyssey* and select **Request book**. One copy is still available.
2. Switch to **Librarian** and approve the request for *The Odyssey*. The available count drops to zero.
3. Select **Return** for the same book. Switch back to **Reader** to see the restored copy and the return date under **My loans**.

## How a loan works

| Action | Loan status | Available copies |
| --- | --- | --- |
| A reader requests a book | `REQUESTED` | Unchanged |
| The librarian approves it | `APPROVED` | Decreases by one |
| The librarian records a return | `RETURNED` | Increases by one |

In the Spring Boot app, approval and return each update the loan and the book in one transaction. The API checks the librarian role, rejects a repeated return and records the dates of checkout and return.

The API locks the book while checking and saving a request. A second request for the same reader and book returns HTTP 409 while the first is pending or approved. The librarian can approve only one copy for that reader at a time. Returning it lets the reader borrow again.

### Editing the catalogue

- Add new books with a whole number of copies from 1 to 9,999. An existing title may have zero available copies. The limit of 9,999 includes copies currently on loan.
- For `PUT /books/{id}`, fetch the latest book and include its `version` in the update. A stale version returns HTTP 409. Once a title has loan history, changing its available count requires the current version.
- A book with loan history cannot be deleted. A simultaneous request and deletion cannot both succeed.
- The dashboard sends the displayed account ID with each loan action. If another tab signs in as someone else, the API rejects the stale action and the dashboard returns to sign-in.

## Run locally

Install JDK 17 or 21, Maven 3.9 and Node.js 22.12 or newer in the 22.x line.

**1. Start the API** in a terminal.

```bash
git clone https://github.com/Mohansai25-Prime/library-management-system.git
cd library-management-system
mvn spring-boot:run
```

**2. Start the web app** in another terminal from the repository root.

```bash
cd frontend
npm install
npm run dev
```

Open [Library desk](http://127.0.0.1:5173). The Vite development server forwards requests from `/api` to the Spring Boot server on port 8080.

**3. Try a complete loan.** Use fictional names and test credentials. The first registration in an empty database creates the librarian. Later registrations create readers.

1. Create the librarian account and add *The Odyssey* by Homer with one copy.
2. In a private browser window, register a second account. Request that book.
3. Refresh the librarian window and approve the request. The available count falls to zero.
4. Record the return. Refresh the reader window and check that the book is available again.

## Storage

The default H2 database resets when the Java process stops. For persistent storage, create a dedicated empty MySQL database such as `library_db`. Set these environment variables in the shell that launches Maven.

| Variable | Value |
| --- | --- |
| `LIBRARY_DB_URL` | `jdbc:mysql://localhost:3306/library_db` |
| `LIBRARY_DB_USER` | A local user with access to that database |
| `LIBRARY_DB_PASSWORD` | The password for that local user |

Keep credentials outside the repository. The first-account setup and automatic schema updates are intended for a single development instance.

## Code and tests

- [Controllers](src/main/java/com/library/librarymanagement/controller) handle registration, sessions, catalogue queries and loans.
- [React components](frontend/src) render the catalogue, reader history and librarian controls.
- [Demo state](frontend/src/demoState.js) keeps sample loans and inventory in session storage, separate from the Spring Boot API.
- [Demo test](demo.cjs) checks both roles, stock, refresh and reset on desktop and mobile.
- [Loan integration test](src/test/java/com/library/librarymanagement/LibraryFlowTest.java) checks permissions, duplicate requests, repeated returns and copy counts.
- [Concurrency tests](src/test/java/com/library/librarymanagement/BorrowConcurrencyTest.java) cover competing requests, approval of the last copy, simultaneous deletion and borrowing, stale edits and account changes between tabs.
- [Chrome test](loans.cjs) uses two browser sessions to check registration, search, checkout, return and sign-in on desktop and mobile.

Run `mvn test` from the root and `npm run build` from `frontend` after installing the client dependencies. The [automated checks](https://github.com/Mohansai25-Prime/library-management-system/actions/workflows/check.yml) run the packaged API against H2 and open the React client in Chrome.
