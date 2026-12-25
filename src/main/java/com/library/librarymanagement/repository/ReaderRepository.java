package com.library.librarymanagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.librarymanagement.model.Reader;

public interface ReaderRepository extends JpaRepository<Reader, Long> {

    Reader findByEmail(String email);

}
