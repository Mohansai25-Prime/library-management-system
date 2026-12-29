package com.library.librarymanagement.controller;

import com.library.librarymanagement.model.Book;
import com.library.librarymanagement.repository.BookRepository;
import com.library.librarymanagement.repository.BorrowRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

import static com.library.librarymanagement.controller.ReaderController.requireLibrarian;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/books")
public class BookController {
    private final BookRepository repository;
    private final BorrowRepository loans;

    public BookController(BookRepository repository, BorrowRepository loans) {
        this.repository = repository;
        this.loans = loans;
    }

    @GetMapping
    public List<Book> getAllBooks() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public Book getBookById(@PathVariable Long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    public record BookInput(String title, String author, String category, String imageUrl,
                            BigDecimal quantity, Long version) {}

    private String checked(String value, boolean required) {
        if (value != null) value = value.trim();
        if ((required && (value == null || value.isBlank())) || (value != null && value.length() > 255)) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        return value;
    }

    private Book save(Book target, BookInput input) {
        BigDecimal count = input.quantity();
        if (count == null || count.signum() < 0 || count.compareTo(BigDecimal.valueOf(9999)) > 0
                || count.stripTrailingZeros().scale() > 0 || (target.getId() == null && count.signum() == 0)) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        // Include checked-out copies so a return cannot exceed the inventory limit.
        if (target.getId() != null && count.intValueExact()
                + loans.countByBookIdAndStatus(target.getId(), "APPROVED") > 9999) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        target.setTitle(checked(input.title(), true));
        target.setAuthor(checked(input.author(), true));
        target.setCategory(checked(input.category(), false));
        target.setQuantity(count.intValueExact());
        target.setImageUrl(checked(input.imageUrl(), false));
        return repository.save(target);
    }

    @PostMapping
    public Book addBook(@RequestBody BookInput book, HttpSession session) {
        requireLibrarian(session);
        return save(new Book(), book);
    }

    private Book lockedBook(Long id) {
        return repository.findLockedById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    @PutMapping("/{id}")
    @Transactional
    public Book updateBook(@PathVariable Long id, @RequestBody BookInput input, HttpSession session) {
        requireLibrarian(session);
        Book book = lockedBook(id);
        // An earlier catalogue snapshot must not undo a checkout or return.
        if (input.version() != null && !input.version().equals(book.getVersion())) {
            throw new ResponseStatusException(CONFLICT);
        }
        if (input.version() == null && input.quantity() != null
                && input.quantity().compareTo(BigDecimal.valueOf(book.getQuantity())) != 0
                && loans.existsByBookId(id)) {
            throw new ResponseStatusException(CONFLICT);
        }
        return save(book, input);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public void deleteBook(@PathVariable Long id, HttpSession session) {
        requireLibrarian(session);
        // Requests take this same lock before inserting the loan.
        Book book = lockedBook(id);
        if (loans.existsByBookId(id)) throw new ResponseStatusException(CONFLICT);
        repository.delete(book);
    }

    @GetMapping("/search/{title}")
    public List<Book> searchBooks(@PathVariable String title) {
        return repository.findByTitleContainingIgnoreCase(title);
    }

    @GetMapping("/category/{category}")
    public List<Book> getByCategory(@PathVariable String category) {
        return repository.findByCategoryContainingIgnoreCase(category);
    }

    private Sort sort(String field) {
        if (!List.of("title", "category", "author", "quantity", "id").contains(field)) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        return Sort.by(field);
    }

    @GetMapping("/sorted")
    public List<Book> sortBooks(@RequestParam String field) {
        return repository.findAll(sort(field));
    }

    @GetMapping({"/paged", "/pagedSorted"})
    public Page<Book> getBooksPaged(@RequestParam int page, @RequestParam int size,
                                   @RequestParam(defaultValue = "id") String field) {
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(BAD_REQUEST);
        return repository.findAll(PageRequest.of(page, size, sort(field)));
    }
}
