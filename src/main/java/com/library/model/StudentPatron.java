package com.library.model;

/** Student membership: up to 3 concurrent loans, 14-day loan period. */
public class StudentPatron extends Patron {
    public StudentPatron(String patronId, String name, String email, String phone) {
        super(patronId, name, email, phone);
    }

    @Override
    public PatronType getType() {
        return PatronType.STUDENT;
    }

    @Override
    public int getMaxActiveLoans() {
        return 3;
    }

    @Override
    public int getLoanPeriodDays() {
        return 14;
    }
}
