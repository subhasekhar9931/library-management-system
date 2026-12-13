package com.library.repository.memory;

import com.library.model.BookCopy;
import com.library.repository.CopyRepository;

import java.util.Comparator;
import java.util.List;

public class InMemoryCopyRepository extends InMemoryRepository<String, BookCopy> implements CopyRepository {
    public InMemoryCopyRepository() {
        super(BookCopy::getCopyId);
    }

    @Override
    public List<BookCopy> findByIsbn(String isbn) {
        return findAll().stream().filter(c -> c.getIsbn().equals(isbn))
                .sorted(Comparator.comparing(BookCopy::getCopyId)).toList();
    }

    @Override
    public List<BookCopy> findByBranch(String branchId) {
        return findAll().stream().filter(c -> branchId.equals(c.getBranchId()))
                .sorted(Comparator.comparing(BookCopy::getCopyId)).toList();
    }
}
