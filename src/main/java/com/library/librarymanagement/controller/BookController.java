package com.library.librarymanagement.controller;

import com.library.librarymanagement.model.Book;
import com.library.librarymanagement.repository.BookRepository;
import com.library.librarymanagement.repository.BorrowRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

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

    private Book save(Book target, Book input) {
        if (input.getTitle() == null || input.getTitle().isBlank() || input.getAuthor() == null
                || input.getAuthor().isBlank() || input.getQuantity() < 0) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        target.setTitle(input.getTitle().trim());
        target.setAuthor(input.getAuthor().trim());
        target.setCategory(input.getCategory());
        target.setQuantity(input.getQuantity());
        target.setImageUrl(input.getImageUrl());
        return repository.save(target);
    }

    @PostMapping
    public Book addBook(@RequestBody Book book, HttpSession session) {
        requireLibrarian(session);
        return save(new Book(), book);
    }

    @PutMapping("/{id}")
    public Book updateBook(@PathVariable Long id, @RequestBody Book book, HttpSession session) {
        requireLibrarian(session);
        return save(getBookById(id), book);
    }

    @DeleteMapping("/{id}")
    public void deleteBook(@PathVariable Long id, HttpSession session) {
        requireLibrarian(session);
        if (loans.existsByBookId(id)) throw new ResponseStatusException(CONFLICT);
        repository.deleteById(id);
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
