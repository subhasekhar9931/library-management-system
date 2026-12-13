package com.library.model;

/** Regular membership: up to 5 concurrent loans, 21-day loan period. */
public class RegularPatron extends Patron {
    public RegularPatron(String patronId, String name, String email, String phone) {
        super(patronId, name, email, phone);
    }

    @Override
    public PatronType getType() {
        return PatronType.REGULAR;
    }

    @Override
    public int getMaxActiveLoans() {
        return 5;
    }

    @Override
    public int getLoanPeriodDays() {
        return 21;
    }
}
