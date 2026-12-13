package com.library.repository;

import com.library.model.Reservation;

import java.util.List;

public interface ReservationRepository extends Repository<String, Reservation> {
    /** Open (pending or ready) reservations for a title, oldest first - i.e. the FIFO queue. */
    List<Reservation> findOpenByIsbn(String isbn);

    List<Reservation> findByPatron(String patronId);
}
