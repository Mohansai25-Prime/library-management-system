package com.library.librarymanagement.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import com.library.librarymanagement.model.Borrow;

public interface BorrowRepository extends JpaRepository<Borrow, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Borrow> findLockedById(Long id);

    List<Borrow> findByReaderId(Long readerId);
    boolean existsByBookIdAndReaderIdAndStatusIn(Long bookId, Long readerId, List<String> states);
    boolean existsByBookId(Long bookId);
    long countByBookIdAndStatus(Long bookId, String status);
}
