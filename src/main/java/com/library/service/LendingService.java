package com.library.service;

import com.library.exception.BusinessRuleException;
import com.library.exception.EntityNotFoundException;
import com.library.model.BookCopy;
import com.library.model.CopyStatus;
import com.library.model.LoanRecord;
import com.library.model.Patron;
import com.library.repository.CopyRepository;
import com.library.repository.LoanRepository;
import com.library.repository.Repository;
import com.library.util.IdGenerator;
import com.library.util.Validation;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.logging.Logger;

/** Checkout and return workflow. Lending limits and loan periods come from the {@link Patron} (polymorphism). */
public class LendingService {
    private static final Logger LOG = Logger.getLogger(LendingService.class.getName());

    private final Repository<String, Patron> patrons;
    private final CopyRepository copies;
    private final LoanRepository loans;
    private final ReservationService reservationService;
    private final Clock clock;

    public LendingService(Repository<String, Patron> patrons, CopyRepository copies, LoanRepository loans,
                          ReservationService reservationService, Clock clock) {
        this.patrons = patrons;
        this.copies = copies;
        this.loans = loans;
        this.reservationService = reservationService;
        this.clock = clock;
    }

    /** Convenience: check out whichever copy of the title is on the shelf (or held for this patron) at a branch. */
    public synchronized LoanRecord checkoutByIsbn(String patronId, String isbn, String branchId) {
        String normalized = Validation.normalizeIsbn(isbn);
        BookCopy copy = copies.findByIsbn(normalized).stream()
                .filter(c -> branchId.equals(c.getBranchId()))
                .filter(c -> c.isAvailable()
                        || (c.getStatus() == CopyStatus.RESERVED && patronId.equals(c.getReservedForPatronId())))
                .findFirst()
                .orElseThrow(() -> {
                    LOG.warning("No available copy of " + normalized + " at branch " + branchId);
                    return new BusinessRuleException("No available copy of " + normalized + " at branch " + branchId);
                });
        return checkout(patronId, copy.getCopyId());
    }

    public synchronized LoanRecord checkout(String patronId, String copyId) {
        Patron patron = patrons.findById(patronId).orElseThrow(() -> {
            LOG.warning("Checkout failed - unknown patron " + patronId);
            return new EntityNotFoundException("Patron", patronId);
        });
        BookCopy copy = copies.findById(copyId).orElseThrow(() -> {
            LOG.warning("Checkout failed - unknown copy " + copyId);
            return new EntityNotFoundException("Copy", copyId);
        });

        if (copy.getStatus() == CopyStatus.RESERVED) {
            if (!patronId.equals(copy.getReservedForPatronId())) {
                LOG.warning("Checkout denied: copy " + copyId + " is held for another patron");
                throw new BusinessRuleException("Copy " + copyId + " is being held for another patron");
            }
        } else if (!copy.isAvailable()) {
            LOG.warning("Checkout denied: copy " + copyId + " is " + copy.getStatus());
            throw new BusinessRuleException("Copy " + copyId + " is not available (" + copy.getStatus() + ")");
        }
        if (!patron.canBorrowMore()) {
            LOG.warning(() -> "Checkout denied: " + patron + " reached the limit of " + patron.getMaxActiveLoans());
            throw new BusinessRuleException(patron.getName() + " has reached the limit of "
                    + patron.getMaxActiveLoans() + " active loans");
        }

        LocalDate today = LocalDate.now(clock);
        LoanRecord loan = new LoanRecord(IdGenerator.next("LOAN"), patronId, copyId, copy.getIsbn(),
                copy.getBranchId(), today, today.plusDays(patron.getLoanPeriodDays()));

        reservationService.fulfill(patronId, copy); // no-op unless this copy was held for the patron
        copy.markBorrowed();
        copies.save(copy);
        loans.save(loan);
        patron.recordLoan(loan);
        LOG.info(() -> "Checkout: " + loan + " by " + patron);
        return loan;
    }

    /** Returns a copy; if someone is waiting for the title it is held for them and they are notified. */
    public synchronized LoanRecord returnCopy(String copyId) {
        BookCopy copy = copies.findById(copyId).orElseThrow(() -> {
            LOG.warning("Return failed - unknown copy " + copyId);
            return new EntityNotFoundException("Copy", copyId);
        });
        LoanRecord loan = loans.findActive().stream()
                .filter(l -> l.getCopyId().equals(copyId)).findFirst()
                .orElseThrow(() -> {
                    LOG.warning("Return failed - copy " + copyId + " is not on loan");
                    return new BusinessRuleException("Copy " + copyId + " is not currently on loan");
                });

        LocalDate today = LocalDate.now(clock);
        loan.markReturned(today);
        loans.save(loan);
        copy.markAvailable();
        copies.save(copy);
        long overdue = loan.daysOverdue(today);
        LOG.info(() -> "Return: " + loan + (overdue > 0 ? " - " + overdue + " day(s) overdue" : ""));

        reservationService.offerCopy(copy);
        return loan;
    }

    public List<LoanRecord> getActiveLoans() {
        return loans.findActive();
    }

    public List<LoanRecord> getOverdueLoans() {
        LocalDate today = LocalDate.now(clock);
        return loans.findActive().stream().filter(l -> l.isOverdue(today)).toList();
    }
}
