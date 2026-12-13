package com.library.model;

import com.library.util.Validation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Abstract library member. Membership tiers ({@link StudentPatron}, {@link RegularPatron},
 * {@link PremiumPatron}) override the lending policy (polymorphism) while sharing identity,
 * contact details, borrowing history, preferences and an in-app notification inbox.
 */
public abstract class Patron {
    private final String patronId;
    private String name;
    private String email;
    private String phone;
    private final List<LoanRecord> borrowingHistory = new ArrayList<>();
    private final Set<String> preferredGenres = new LinkedHashSet<>();
    private final List<String> notifications = new ArrayList<>();

    protected Patron(String patronId, String name, String email, String phone) {
        this.patronId = patronId;
        this.name = Validation.requireText(name, "name");
        this.email = Validation.requireEmail(email);
        this.phone = phone == null ? "" : phone.trim();
    }

    // ---- polymorphic lending policy ----
    public abstract PatronType getType();

    public abstract int getMaxActiveLoans();

    public abstract int getLoanPeriodDays();

    // ---- identity & contact details ----
    public String getPatronId() {
        return patronId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public void updateDetails(String name, String email, String phone) {
        if (name != null) {
            this.name = Validation.requireText(name, "name");
        }
        if (email != null) {
            this.email = Validation.requireEmail(email);
        }
        if (phone != null) {
            this.phone = phone.trim();
        }
    }

    // ---- borrowing history ----
    public void recordLoan(LoanRecord loan) {
        borrowingHistory.add(loan);
    }

    public List<LoanRecord> getBorrowingHistory() {
        return Collections.unmodifiableList(borrowingHistory);
    }

    public List<LoanRecord> getActiveLoans() {
        return borrowingHistory.stream().filter(LoanRecord::isActive).toList();
    }

    public boolean canBorrowMore() {
        return getActiveLoans().size() < getMaxActiveLoans();
    }

    // ---- preferences (used by the recommender) ----
    public void addPreferredGenre(String genre) {
        preferredGenres.add(Validation.requireText(genre, "genre"));
    }

    public Set<String> getPreferredGenres() {
        return Collections.unmodifiableSet(preferredGenres);
    }

    // ---- notifications ----
    public void receiveNotification(String message) {
        notifications.add(message);
    }

    public List<String> getNotifications() {
        return Collections.unmodifiableList(notifications);
    }

    @Override
    public String toString() {
        return getType() + " patron " + name + " (" + patronId + ")";
    }
}
