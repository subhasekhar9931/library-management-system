package com.library.repository.memory;

import com.library.model.Reservation;
import com.library.repository.ReservationRepository;

import java.util.Comparator;
import java.util.List;

public class InMemoryReservationRepository extends InMemoryRepository<String, Reservation>
        implements ReservationRepository {
    public InMemoryReservationRepository() {
        super(Reservation::getReservationId);
    }

    @Override
    public List<Reservation> findOpenByIsbn(String isbn) {
        return findAll().stream().filter(r -> r.getIsbn().equals(isbn) && r.isOpen())
                .sorted(Comparator.comparing(Reservation::getCreatedAt)
                        .thenComparing(Reservation::getReservationId)).toList();
    }

    @Override
    public List<Reservation> findByPatron(String patronId) {
        return findAll().stream().filter(r -> r.getPatronId().equals(patronId))
                .sorted(Comparator.comparing(Reservation::getCreatedAt)
                        .thenComparing(Reservation::getReservationId)).toList();
    }
}
