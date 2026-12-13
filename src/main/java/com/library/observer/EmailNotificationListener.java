package com.library.observer;

import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Patron;
import com.library.model.Reservation;

import java.util.logging.Logger;

/** Simulated e-mail channel (the brief excludes external APIs, so it only logs what it would send). */
public class EmailNotificationListener implements ReservationListener {
    private static final Logger LOG = Logger.getLogger(EmailNotificationListener.class.getName());

    @Override
    public void onReservationReady(Reservation reservation, Patron patron, Book book, BookCopy copy) {
        LOG.info(() -> "[EMAIL to " + patron.getEmail() + "] Your reserved book \"" + book.getTitle()
                + "\" is now available at branch " + copy.getBranchId());
    }
}
