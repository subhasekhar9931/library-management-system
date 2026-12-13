package com.library.service;

import com.library.exception.BusinessRuleException;
import com.library.exception.EntityNotFoundException;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Branch;
import com.library.model.CopyStatus;
import com.library.repository.CopyRepository;
import com.library.repository.Repository;
import com.library.util.IdGenerator;
import com.library.util.Validation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.logging.Logger;

/** Branches, physical copies and availability reporting. */
public class InventoryService {
    private static final Logger LOG = Logger.getLogger(InventoryService.class.getName());

    private final Repository<String, Branch> branches;
    private final Repository<String, Book> books;
    private final CopyRepository copies;
    private final ReservationService reservationService;

    public InventoryService(Repository<String, Branch> branches, Repository<String, Book> books,
                            CopyRepository copies, ReservationService reservationService) {
        this.branches = branches;
        this.books = books;
        this.copies = copies;
        this.reservationService = reservationService;
    }

    public Branch addBranch(String name, String address) {
        Branch branch = new Branch(IdGenerator.next("BR"), Validation.requireText(name, "branch name"), address);
        branches.save(branch);
        LOG.info(() -> "Branch added: " + branch);
        return branch;
    }

    public Branch getBranch(String branchId) {
        return branches.findById(branchId).orElseThrow(() -> new EntityNotFoundException("Branch", branchId));
    }

    public List<Branch> getBranches() {
        return branches.findAll().stream().sorted(Comparator.comparing(Branch::getBranchId)).toList();
    }

    /** Adds physical copies of an existing title to a branch. Waiting patrons are served first. */
    public List<BookCopy> addCopies(String isbn, String branchId, int count) {
        if (count < 1) {
            throw new IllegalArgumentException("count must be >= 1");
        }
        String normalized = Validation.normalizeIsbn(isbn);
        Book book = books.findById(normalized).orElseThrow(() -> new EntityNotFoundException("Book", normalized));
        Branch branch = getBranch(branchId);

        List<BookCopy> added = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            BookCopy copy = new BookCopy(IdGenerator.next("CP"), normalized, branch.getBranchId());
            copies.save(copy);
            added.add(copy);
            reservationService.offerCopy(copy);
        }
        LOG.info(() -> "Added " + count + " copy/copies of \"" + book.getTitle() + "\" to " + branch);
        return added;
    }

    public void removeCopy(String copyId) {
        BookCopy copy = copies.findById(copyId).orElseThrow(() -> new EntityNotFoundException("Copy", copyId));
        if (!copy.isAvailable()) {
            throw new BusinessRuleException("Copy " + copyId + " cannot be removed while " + copy.getStatus());
        }
        copies.delete(copyId);
        LOG.info(() -> "Copy removed: " + copyId);
    }

    public List<BookCopy> getAvailableCopies(String isbn) {
        return copies.findByIsbn(Validation.normalizeIsbn(isbn)).stream().filter(BookCopy::isAvailable).toList();
    }

    public List<BookCopy> getBorrowedCopies() {
        return copies.findAll().stream().filter(c -> c.getStatus() == CopyStatus.BORROWED)
                .sorted(Comparator.comparing(BookCopy::getCopyId)).toList();
    }

    public List<BookCopy> getCopiesAtBranch(String branchId) {
        return copies.findByBranch(branchId);
    }

    public InventorySummary getSummary(String isbn) {
        String normalized = Validation.normalizeIsbn(isbn);
        Book book = books.findById(normalized).orElseThrow(() -> new EntityNotFoundException("Book", normalized));
        List<BookCopy> list = copies.findByIsbn(normalized);
        return new InventorySummary(normalized, book.getTitle(), list.size(),
                count(list, CopyStatus.AVAILABLE), count(list, CopyStatus.BORROWED),
                count(list, CopyStatus.RESERVED), count(list, CopyStatus.IN_TRANSIT));
    }

    public List<InventorySummary> getFullReport() {
        return books.findAll().stream().map(b -> getSummary(b.getIsbn()))
                .sorted(Comparator.comparing(InventorySummary::title, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    private static long count(List<BookCopy> list, CopyStatus status) {
        return list.stream().filter(c -> c.getStatus() == status).count();
    }
}
