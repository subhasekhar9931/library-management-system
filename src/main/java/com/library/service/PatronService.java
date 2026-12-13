package com.library.service;

import com.library.exception.EntityNotFoundException;
import com.library.model.LoanRecord;
import com.library.model.Patron;
import com.library.model.PatronFactory;
import com.library.model.PatronType;
import com.library.repository.Repository;
import com.library.util.IdGenerator;

import java.util.Comparator;
import java.util.List;
import java.util.logging.Logger;

/** Registers patrons, updates their details and exposes their borrowing history. */
public class PatronService {
    private static final Logger LOG = Logger.getLogger(PatronService.class.getName());

    private final Repository<String, Patron> patrons;

    public PatronService(Repository<String, Patron> patrons) {
        this.patrons = patrons;
    }

    public Patron registerPatron(PatronType type, String name, String email, String phone) {
        Patron patron = PatronFactory.create(type, IdGenerator.next("PAT"), name, email, phone);
        patrons.save(patron);
        LOG.info(() -> "Patron registered: " + patron);
        return patron;
    }

    /** Partial update: {@code null} arguments leave the field unchanged. */
    public Patron updatePatron(String patronId, String name, String email, String phone) {
        Patron patron = getPatron(patronId);
        patron.updateDetails(name, email, phone);
        patrons.save(patron);
        LOG.info(() -> "Patron updated: " + patron);
        return patron;
    }

    public void addPreferredGenre(String patronId, String genre) {
        getPatron(patronId).addPreferredGenre(genre);
    }

    public Patron getPatron(String patronId) {
        return patrons.findById(patronId).orElseThrow(() -> {
            LOG.warning("Patron not found: " + patronId);
            return new EntityNotFoundException("Patron", patronId);
        });
    }

    public List<Patron> getAllPatrons() {
        return patrons.findAll().stream().sorted(Comparator.comparing(Patron::getPatronId)).toList();
    }

    public List<LoanRecord> getBorrowingHistory(String patronId) {
        return getPatron(patronId).getBorrowingHistory();
    }
}
