package com.library.model;

import com.library.exception.BusinessRuleException;

/** A physical copy of a {@link Book} that lives in exactly one branch (or is in transit between two). */
public class BookCopy {
    private final String copyId;
    private final String isbn;
    private String branchId;
    private CopyStatus status = CopyStatus.AVAILABLE;
    private String reservedForPatronId;

    public BookCopy(String copyId, String isbn, String branchId) {
        this.copyId = copyId;
        this.isbn = isbn;
        this.branchId = branchId;
    }

    public String getCopyId() {
        return copyId;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getBranchId() {
        return branchId;
    }

    public CopyStatus getStatus() {
        return status;
    }

    public String getReservedForPatronId() {
        return reservedForPatronId;
    }

    public boolean isAvailable() {
        return status == CopyStatus.AVAILABLE;
    }

    // ---- state transitions: the copy guards its own invariants ----

    public void markBorrowed() {
        if (status != CopyStatus.AVAILABLE && status != CopyStatus.RESERVED) {
            throw new BusinessRuleException("Copy " + copyId + " cannot be borrowed while " + status);
        }
        status = CopyStatus.BORROWED;
        reservedForPatronId = null;
    }

    public void markAvailable() {
        status = CopyStatus.AVAILABLE;
        reservedForPatronId = null;
    }

    public void markReservedFor(String patronId) {
        if (status != CopyStatus.AVAILABLE) {
            throw new BusinessRuleException("Copy " + copyId + " cannot be held while " + status);
        }
        status = CopyStatus.RESERVED;
        reservedForPatronId = patronId;
    }

    public void markInTransit() {
        if (status != CopyStatus.AVAILABLE) {
            throw new BusinessRuleException("Copy " + copyId + " cannot be transferred while " + status);
        }
        status = CopyStatus.IN_TRANSIT;
    }

    public void arriveAt(String newBranchId) {
        if (status != CopyStatus.IN_TRANSIT) {
            throw new BusinessRuleException("Copy " + copyId + " is not in transit");
        }
        this.branchId = newBranchId;
        markAvailable();
    }

    @Override
    public String toString() {
        return "Copy " + copyId + " [" + status + " @ " + branchId + "]";
    }
}
