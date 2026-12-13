package com.library.repository;

import com.library.model.BookCopy;

import java.util.List;

public interface CopyRepository extends Repository<String, BookCopy> {
    List<BookCopy> findByIsbn(String isbn);

    List<BookCopy> findByBranch(String branchId);
}
