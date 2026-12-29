package com.library.librarymanagement.controller;

import com.library.librarymanagement.model.Book;
import com.library.librarymanagement.model.Borrow;
import com.library.librarymanagement.repository.BookRepository;
import com.library.librarymanagement.repository.BorrowRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

import static com.library.librarymanagement.controller.ReaderController.*;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/borrow")
public class BorrowController {
    private final BorrowRepository repository;
    private final BookRepository books;

    public BorrowController(BorrowRepository repository, BookRepository books) {
        this.repository = repository;
        this.books = books;
    }

    // Serialize changes per book, including the check before inserting a new request.
    private Book lockedBook(Long id) {
        return books.findLockedById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    private Borrow lockedLoan(Long id, String expectedStatus) {
        Borrow loan = repository.findLockedById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        if (!expectedStatus.equals(loan.getStatus())) throw new ResponseStatusException(CONFLICT);
        return loan;
    }

    public record NewRequest(Long bookId) {}

    @PostMapping("/request")
    @Transactional
    public Borrow requestBorrow(@RequestBody NewRequest input, HttpSession session) {
        Long readerId = current(session).id();
        if (input.bookId() == null) throw new ResponseStatusException(BAD_REQUEST);
        Book book = lockedBook(input.bookId());
        if (book.getQuantity() == 0 || repository.existsByBookIdAndReaderIdAndStatusIn(
                book.getId(), readerId, List.of("REQUESTED", "APPROVED"))) {
            throw new ResponseStatusException(CONFLICT);
        }
        Borrow loan = new Borrow();
        loan.setReaderId(readerId);
        loan.setBookId(book.getId());
        loan.setStatus("REQUESTED");
        return repository.save(loan);
    }

    @GetMapping("/all")
    public List<Borrow> getAll(HttpSession session) {
        Account account = current(session);
        return account.librarian() ? repository.findAll() : repository.findByReaderId(account.id());
    }

    @PutMapping("/approve/{id}")
    @Transactional
    public Borrow approve(@PathVariable Long id, HttpSession session) {
        requireLibrarian(session);
        Borrow loan = lockedLoan(id, "REQUESTED");
        Book book = lockedBook(loan.getBookId());
        // Duplicate pending requests may already exist from before locking was added.
        if (book.getQuantity() == 0 || repository.existsByBookIdAndReaderIdAndStatusIn(
                book.getId(), loan.getReaderId(), List.of("APPROVED"))) {
            throw new ResponseStatusException(CONFLICT);
        }
        book.setQuantity(book.getQuantity() - 1);
        loan.setBorrowDate(LocalDate.now());
        loan.setStatus("APPROVED");
        return loan;
    }

    @PutMapping("/return/{id}")
    @Transactional
    public Borrow returnBook(@PathVariable Long id, HttpSession session) {
        requireLibrarian(session);
        Borrow loan = lockedLoan(id, "APPROVED");
        Book book = lockedBook(loan.getBookId());
        book.setQuantity(book.getQuantity() + 1);
        loan.setReturnDate(LocalDate.now());
        loan.setStatus("RETURNED");
        return loan;
    }
}
