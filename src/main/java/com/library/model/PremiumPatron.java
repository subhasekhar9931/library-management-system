package com.library.model;

/** Premium membership: up to 10 concurrent loans, 30-day loan period. */
public class PremiumPatron extends Patron {
    public PremiumPatron(String patronId, String name, String email, String phone) {
        super(patronId, name, email, phone);
    }

    @Override
    public PatronType getType() {
        return PatronType.PREMIUM;
    }

    @Override
    public int getMaxActiveLoans() {
        return 10;
    }

    @Override
    public int getLoanPeriodDays() {
        return 30;
    }
}
