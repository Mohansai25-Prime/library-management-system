# Library Management System

[![Library desk checks](https://github.com/Mohansai25-Prime/library-management-system/actions/workflows/check.yml/badge.svg?branch=main)](https://github.com/Mohansai25-Prime/library-management-system/actions/workflows/check.yml)

A Spring Boot API and React app for tracking a library’s available copies and reader loans. I built the project during my Java full-stack internship. This edition runs locally with an in-memory database or a separate MySQL database.

**Java 17 · Spring Boot · Spring Data JPA · React · Vite · H2 / MySQL**

![Library desk desktop preview](library.png)

<details>
<summary>View the mobile layout</summary>

<img src="mobile-library.png" width="310" alt="Library desk phone preview">

</details>

## How a loan works

| Action | Loan status | Available copies |
| --- | --- | --- |
| A reader requests a book | `REQUESTED` | Unchanged |
| The librarian approves it | `APPROVED` | Decreases by one |
| The librarian records a return | `RETURNED` | Increases by one |

Approval and return each update both the loan and the book in one transaction. The API checks the librarian role, rejects a repeated return and records the dates of checkout and return.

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

Keep credentials outside the repository. This is a local learning project. The first-account setup and automatic schema updates are intended for a single development instance.

## Code and tests

- [Controllers](src/main/java/com/library/librarymanagement/controller) handle registration, sessions, catalogue queries and loans.
- [React components](frontend/src) render the catalogue, reader history and librarian controls.
- [Loan integration test](src/test/java/com/library/librarymanagement/LibraryFlowTest.java) checks permissions, duplicate requests, repeated returns and copy counts.
- [Chrome test](loans.cjs) uses two browser sessions to check registration, search, checkout, return and sign-in on desktop and mobile.

Run `mvn test` from the root and `npm run build` from `frontend` after installing the client dependencies. The [automated checks](https://github.com/Mohansai25-Prime/library-management-system/actions/workflows/check.yml) run the packaged API against H2 and open the React client in Chrome.
