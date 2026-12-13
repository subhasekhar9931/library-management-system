package com.library.repository;

import com.library.model.LoanRecord;

import java.util.List;

public interface LoanRepository extends Repository<String, LoanRecord> {
    List<LoanRecord> findByPatron(String patronId);

    List<LoanRecord> findActive();
}
