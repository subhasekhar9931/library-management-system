package com.library.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** One checkout of one copy by one patron. Also serves as an entry in the patron's borrowing history. */
public class LoanRecord {
    private final String loanId;
    private final String patronId;
    private final String copyId;
    private final String isbn;
    private final String branchId;
    private final LocalDate checkoutDate;
    private final LocalDate dueDate;
    private LocalDate returnDate;

    public LoanRecord(String loanId, String patronId, String copyId, String isbn, String branchId,
                      LocalDate checkoutDate, LocalDate dueDate) {
        this.loanId = loanId;
        this.patronId = patronId;
        this.copyId = copyId;
        this.isbn = isbn;
        this.branchId = branchId;
        this.checkoutDate = checkoutDate;
        this.dueDate = dueDate;
    }

    public void markReturned(LocalDate date) {
        this.returnDate = date;
    }

    public boolean isActive() {
        return returnDate == null;
    }

    public boolean isOverdue(LocalDate today) {
        return isActive() && today.isAfter(dueDate);
    }

    public long daysOverdue(LocalDate today) {
        return isOverdue(today) ? ChronoUnit.DAYS.between(dueDate, today) : 0;
    }

    public String getLoanId() {
        return loanId;
    }

    public String getPatronId() {
        return patronId;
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

    public LocalDate getCheckoutDate() {
        return checkoutDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    @Override
    public String toString() {
        return loanId + " [isbn=" + isbn + ", out=" + checkoutDate + ", due=" + dueDate
                + ", returned=" + (returnDate == null ? "-" : returnDate) + "]";
    }
}
