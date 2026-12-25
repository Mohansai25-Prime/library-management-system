package com.library.librarymanagement.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.librarymanagement.model.Borrow;

public interface BorrowRepository extends JpaRepository<Borrow, Long> {
    List<Borrow> findByReaderId(Long readerId);
    boolean existsByBookIdAndReaderIdAndStatusIn(Long bookId, Long readerId, List<String> states);
    boolean existsByBookId(Long bookId);
}
