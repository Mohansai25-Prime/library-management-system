package com.library.librarymanagement.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@RestControllerAdvice
class AccountCheck {
    // Tabs share a session cookie. A stale tab must never act on a newly signed-in account.
    // The session alone determines identity and permissions, never the optional header.
    @ModelAttribute
    void checkAccount(@RequestHeader(value = "X-Library-Account", required = false) Long expected,
                      HttpSession session) {
        if (expected != null && !expected.equals(ReaderController.current(session).id())) {
            throw new ResponseStatusException(UNAUTHORIZED);
        }
    }
}
