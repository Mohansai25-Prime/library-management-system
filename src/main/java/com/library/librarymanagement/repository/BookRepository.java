package com.library.librarymanagement.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import com.library.librarymanagement.model.Book;

public interface BookRepository extends JpaRepository<Book, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Book> findLockedById(Long id);

    List<Book> findByTitleContainingIgnoreCase(String title);

    List<Book> findByCategoryContainingIgnoreCase(String category);
}
