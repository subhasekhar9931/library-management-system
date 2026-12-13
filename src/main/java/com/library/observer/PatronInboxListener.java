package com.library.observer;

import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Patron;
import com.library.model.Reservation;

/** Delivers an in-app notification to the patron's inbox. */
public class PatronInboxListener implements ReservationListener {
    @Override
    public void onReservationReady(Reservation reservation, Patron patron, Book book, BookCopy copy) {
        patron.receiveNotification("Good news " + patron.getName() + ": \"" + book.getTitle()
                + "\" is ready for pickup at branch " + copy.getBranchId() + " (reservation "
                + reservation.getReservationId() + ").");
    }
}
