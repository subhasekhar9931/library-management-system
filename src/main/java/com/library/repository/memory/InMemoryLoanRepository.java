package com.library.repository.memory;

import com.library.model.LoanRecord;
import com.library.repository.LoanRepository;

import java.util.Comparator;
import java.util.List;

public class InMemoryLoanRepository extends InMemoryRepository<String, LoanRecord> implements LoanRepository {
    public InMemoryLoanRepository() {
        super(LoanRecord::getLoanId);
    }

    @Override
    public List<LoanRecord> findByPatron(String patronId) {
        return findAll().stream().filter(l -> l.getPatronId().equals(patronId))
                .sorted(Comparator.comparing(LoanRecord::getCheckoutDate)).toList();
    }

    @Override
    public List<LoanRecord> findActive() {
        return findAll().stream().filter(LoanRecord::isActive)
                .sorted(Comparator.comparing(LoanRecord::getDueDate)).toList();
    }
}
