package com.library.librarymanagement.controller;

import com.library.librarymanagement.model.Reader;
import com.library.librarymanagement.repository.ReaderRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/readers")
public class ReaderController {
    private final ReaderRepository repository;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public ReaderController(ReaderRepository repository) {
        this.repository = repository;
    }

    public record Credentials(String name, String email, String password) {}
    public record Account(Long id, String name, boolean librarian) {}

    static Account current(HttpSession session) {
        if (session.getAttribute("account") instanceof Account account) return account;
        throw new ResponseStatusException(UNAUTHORIZED);
    }

    static void requireLibrarian(HttpSession session) {
        if (!current(session).librarian()) throw new ResponseStatusException(FORBIDDEN);
    }

    private String email(Credentials input) {
        if (input.email() == null || input.password() == null
                || input.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        String address = input.email().trim().toLowerCase(Locale.ROOT);
        if (address.length() > 255 || !address.matches("[^@\\s]+@[^@\\s]+")) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        return address;
    }

    private Account signIn(Reader reader, HttpSession session) {
        Account account = new Account(reader.getId(), reader.getName(), reader.isLibrarian());
        session.setAttribute("account", account);
        return account;
    }

    // This single-instance local demo uses the first registration to set up its librarian.
    @PostMapping("/register")
    public synchronized Account register(@RequestBody Credentials input, HttpSession session) {
        String email = email(input);
        if (input.name() == null || input.name().isBlank() || input.name().trim().length() > 80
                || input.password().length() < 8 || input.password().isBlank()) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        if (repository.findByEmail(email) != null) throw new ResponseStatusException(CONFLICT);
        Reader reader = new Reader();
        reader.setName(input.name().trim());
        reader.setEmail(email);
        reader.setPassword(encoder.encode(input.password()));
        reader.setLibrarian(repository.count() == 0);
        return signIn(repository.save(reader), session);
    }

    @PostMapping("/login")
    public Account login(@RequestBody Credentials input, HttpSession session) {
        Reader reader = repository.findByEmail(email(input));
        if (reader == null || !encoder.matches(input.password(), reader.getPassword())) {
            throw new ResponseStatusException(UNAUTHORIZED);
        }
        return signIn(reader, session);
    }

    @GetMapping("/me")
    public Account me(HttpSession session) {
        return current(session);
    }

    @PostMapping("/logout")
    public void logout(HttpSession session) {
        session.invalidate();
    }
}
