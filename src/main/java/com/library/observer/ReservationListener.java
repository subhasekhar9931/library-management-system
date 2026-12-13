package com.library.observer;

import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Patron;
import com.library.model.Reservation;

/** Observer pattern: implemented by anything that wants to react when a reserved title becomes available. */
public interface ReservationListener {
    void onReservationReady(Reservation reservation, Patron patron, Book book, BookCopy copy);
}
