package com.library.librarymanagement;

import com.library.librarymanagement.controller.ReaderController.Account;
import com.library.librarymanagement.model.Book;
import com.library.librarymanagement.model.Borrow;
import com.library.librarymanagement.repository.BookRepository;
import com.library.librarymanagement.repository.BorrowRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:borrowtest;LOCK_TIMEOUT=10000",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class BorrowConcurrencyTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired BookRepository books;
    @Autowired BorrowRepository loans;
    private Long bookId;

    @BeforeEach
    void setUp() {
        loans.deleteAll();
        books.deleteAll();
        Book book = new Book();
        book.setTitle("The Odyssey");
        book.setAuthor("Homer");
        book.setQuantity(3);
        bookId = books.save(book).getId();
    }

    private MockHttpSession session(long id, boolean librarian) {
        var session = new MockHttpSession();
        session.setAttribute("account", new Account(id, "User " + id, librarian));
        return session;
    }

    private int request(long reader) throws Exception {
        return mvc.perform(post("/borrow/request").session(session(reader, false))
                        .contentType(APPLICATION_JSON).content("{\"bookId\":" + bookId + "}"))
                .andReturn().getResponse().getStatus();
    }

    private int approve(Long id) throws Exception {
        return mvc.perform(put("/borrow/approve/{id}", id).session(session(1, true)))
                .andReturn().getResponse().getStatus();
    }

    private int copies() {
        return books.findById(bookId).orElseThrow().getQuantity();
    }

    private Long pending(long reader) {
        Borrow loan = new Borrow();
        loan.setBookId(bookId);
        loan.setReaderId(reader);
        loan.setStatus("REQUESTED");
        return loans.save(loan).getId();
    }

    // Each request has its own session and transaction, even for the same account.
    private List<Integer> together(Callable<Integer> first, Callable<Integer> second) throws Exception {
        var start = new CyclicBarrier(2);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var a = pool.submit(() -> { start.await(5, TimeUnit.SECONDS); return first.call(); });
            var b = pool.submit(() -> { start.await(5, TimeUnit.SECONDS); return second.call(); });
            return List.of(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void simultaneousRequestsCreateOnlyOnePendingLoan() throws Exception {
        assertThat(together(() -> request(2), () -> request(2))).containsExactlyInAnyOrder(200, 409);
        assertThat(loans.findAll()).extracting(Borrow::getStatus).containsExactly("REQUESTED");
        assertThat(copies()).isEqualTo(3);
    }

    @Test
    void preexistingDuplicatesCannotBothBeApproved() throws Exception {
        Long first = pending(2);
        Long duplicate = pending(2);
        assertThat(approve(first)).isEqualTo(200);
        assertThat(approve(duplicate)).isEqualTo(409);
        assertThat(copies()).isEqualTo(2);
        assertThat(loans.findById(duplicate).orElseThrow().getStatus()).isEqualTo("REQUESTED");
    }

    @Test
    void simultaneousApprovalsOfDuplicateRequestsTakeOnlyOneCopy() throws Exception {
        Long first = pending(2);
        Long duplicate = pending(2);
        assertThat(together(() -> approve(first), () -> approve(duplicate))).containsExactlyInAnyOrder(200, 409);
        assertThat(loans.findAll()).extracting(Borrow::getStatus).containsExactlyInAnyOrder("APPROVED", "REQUESTED");
        assertThat(copies()).isEqualTo(2);
    }

    @Test
    void approvingTheSameRequestTwiceConcurrentlyTakesOneCopy() throws Exception {
        Long id = pending(2);
        assertThat(together(() -> approve(id), () -> approve(id))).containsExactlyInAnyOrder(200, 409);
        assertThat(copies()).isEqualTo(2);
    }

    @Test
    void otherReadersCanBorrowAndTheOriginalReaderCanBorrowAgainAfterReturn() throws Exception {
        Long first = pending(2);
        assertThat(approve(first)).isEqualTo(200);
        assertThat(request(2)).isEqualTo(409);
        assertThat(request(3)).isEqualTo(200);
        assertThat(approve(loans.findByReaderId(3L).get(0).getId())).isEqualTo(200);
        assertThat(copies()).isEqualTo(1);
        assertThat(mvc.perform(put("/borrow/return/{id}", first).session(session(1, true)))
                .andReturn().getResponse().getStatus()).isEqualTo(200);
        assertThat(request(2)).isEqualTo(200);
        assertThat(copies()).isEqualTo(2);
    }

    private int deleteBook() throws Exception {
        return mvc.perform(delete("/books/{id}", bookId).session(session(1, true)))
                .andReturn().getResponse().getStatus();
    }

    @Test
    void deletingAndRequestingTheSameBookCannotLeaveAnOrphan() throws Exception {
        List<Integer> result = together(this::deleteBook, () -> request(2));
        if (result.get(0) == 200) {
            assertThat(result.get(1)).isEqualTo(404);
            assertThat(loans.existsByBookId(bookId)).isFalse();
            assertThat(books.existsById(bookId)).isFalse();
        } else {
            assertThat(result).containsExactly(409, 200);
            assertThat(books.existsById(bookId)).isTrue();
            assertThat(loans.existsByBookId(bookId)).isTrue();
        }
    }

    @Test
    void onlyOneReaderCanTakeTheLastCopy() throws Exception {
        Book book = books.findById(bookId).orElseThrow();
        book.setQuantity(1);
        books.save(book);
        Long first = pending(2);
        Long second = pending(3);
        assertThat(together(() -> approve(first), () -> approve(second))).containsExactlyInAnyOrder(200, 409);
        assertThat(copies()).isZero();
    }

    @Test
    void aStaleCatalogueEditCannotRestoreACheckedOutCopy() throws Exception {
        String original = mvc.perform(get("/books/{id}", bookId)).andReturn().getResponse().getContentAsString();
        Long loan = pending(2);
        assertThat(approve(loan)).isEqualTo(200);
        assertThat(mvc.perform(put("/books/{id}", bookId).session(session(1, true))
                .contentType(APPLICATION_JSON).content(original)).andReturn().getResponse().getStatus()).isEqualTo(409);
        assertThat(copies()).isEqualTo(2);
        assertThat(deleteBook()).isEqualTo(409);
        String current = mvc.perform(get("/books/{id}", bookId)).andReturn().getResponse().getContentAsString();
        assertThat(mvc.perform(put("/books/{id}", bookId).session(session(1, true))
                .contentType(APPLICATION_JSON).content(current.replace("The Odyssey", "Odyssey")))
                .andReturn().getResponse().getStatus()).isEqualTo(200);
        assertThat(books.findById(bookId).orElseThrow().getTitle()).isEqualTo("Odyssey");
        assertThat(copies()).isEqualTo(2);
    }

    @Test
    void booksWithoutAnExplicitVersionCanStillBeCheckedOut() throws Exception {
        jdbc.update("insert into book (title, author, quantity) values ('Legacy', 'Author', 3)");
        Book existing = books.findAll().stream().filter(b -> "Legacy".equals(b.getTitle())).findFirst().orElseThrow();
        bookId = existing.getId();
        assertThat(existing.getVersion()).isZero();
        assertThat(approve(pending(2))).isEqualTo(200);
        assertThat(copies()).isEqualTo(2);
        assertThat(books.findById(bookId).orElseThrow().getVersion()).isEqualTo(1L);
    }

    @Test
    void stockEditsLeaveRoomForCheckedOutCopiesToReturn() throws Exception {
        Long loan = pending(2);
        assertThat(approve(loan)).isEqualTo(200);
        Long version = books.findById(bookId).orElseThrow().getVersion();
        String edit = """
                {"title":"The Odyssey","author":"Homer","quantity":9999,"version":%d}
                """.formatted(version);
        assertThat(mvc.perform(put("/books/{id}", bookId).session(session(1, true))
                .contentType(APPLICATION_JSON).content(edit)).andReturn().getResponse().getStatus()).isEqualTo(400);
        assertThat(mvc.perform(put("/books/{id}", bookId).session(session(1, true))
                .contentType(APPLICATION_JSON).content(edit.replace("9999", "9998")))
                .andReturn().getResponse().getStatus()).isEqualTo(200);
        assertThat(mvc.perform(put("/borrow/return/{id}", loan).session(session(1, true)))
                .andReturn().getResponse().getStatus()).isEqualTo(200);
        assertThat(copies()).isEqualTo(9999);
    }

    @Test
    void invalidCopyCountsAreNotSilentlyStored() throws Exception {
        for (String count : List.of("1.5", "0", "-1", "null", "10000")) {
            String body = """
                    {"title":"New book","author":"Author","quantity":%s}
                    """.formatted(count);
            assertThat(mvc.perform(post("/books").session(session(1, true))
                    .contentType(APPLICATION_JSON).content(body)).andReturn().getResponse().getStatus())
                    .as("quantity %s", count).isEqualTo(400);
        }
        assertThat(books.count()).isEqualTo(1);
    }

    @Test
    void changedSessionCannotSubmitForAnotherReader() throws Exception {
        assertThat(mvc.perform(post("/borrow/request").session(session(3, false))
                .header("X-Library-Account", "2").contentType(APPLICATION_JSON)
                .content("{\"bookId\":" + bookId + "}")).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(loans.findAll()).isEmpty();
    }

    @Test
    void invalidRegistrationDoesNotCreateAnAccount() throws Exception {
        for (String email : List.of("@", "name@", "a b@example.test", "a".repeat(256) + "@test")) {
            String body = """
                    {"name":"Example","email":"%s","password":"sample-only"}
                    """.formatted(email);
            assertThat(mvc.perform(post("/readers/register").contentType(APPLICATION_JSON).content(body))
                    .andReturn().getResponse().getStatus()).isEqualTo(400);
        }
    }
}
