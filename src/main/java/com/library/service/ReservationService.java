package com.library.service;

import com.library.exception.BusinessRuleException;
import com.library.exception.EntityNotFoundException;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Patron;
import com.library.model.Reservation;
import com.library.model.ReservationStatus;
import com.library.observer.ReservationListener;
import com.library.repository.CopyRepository;
import com.library.repository.Repository;
import com.library.repository.ReservationRepository;
import com.library.util.IdGenerator;
import com.library.util.Validation;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

/**
 * FIFO reservation queue per title. Acts as the <em>Subject</em> of the Observer pattern: when a returned
 * (or newly arrived) copy is matched with the first waiting patron, every registered
 * {@link ReservationListener} is notified.
 */
public class ReservationService {
    private static final Logger LOG = Logger.getLogger(ReservationService.class.getName());

    private final ReservationRepository reservations;
    private final Repository<String, Book> books;
    private final Repository<String, Patron> patrons;
    private final CopyRepository copies;
    private final Clock clock;
    private final List<ReservationListener> listeners = new CopyOnWriteArrayList<>();

    public ReservationService(ReservationRepository reservations, Repository<String, Book> books,
                              Repository<String, Patron> patrons, CopyRepository copies, Clock clock) {
        this.reservations = reservations;
        this.books = books;
        this.patrons = patrons;
        this.copies = copies;
        this.clock = clock;
    }

    public void addListener(ReservationListener listener) {
        listeners.add(listener);
    }

    public void removeListener(ReservationListener listener) {
        listeners.remove(listener);
    }

    /** Reserve a title whose copies are all out. If a copy is on the shelf, the patron should just check it out. */
    public synchronized Reservation reserve(String patronId, String isbn) {
        String normalized = Validation.normalizeIsbn(isbn);
        Patron patron = patrons.findById(patronId)
                .orElseThrow(() -> new EntityNotFoundException("Patron", patronId));
        Book book = books.findById(normalized)
                .orElseThrow(() -> new EntityNotFoundException("Book", normalized));

        List<BookCopy> bookCopies = copies.findByIsbn(normalized);
        if (bookCopies.isEmpty()) {
            throw new BusinessRuleException("\"" + book.getTitle() + "\" has no copies in the library");
        }
        if (bookCopies.stream().anyMatch(BookCopy::isAvailable)) {
            throw new BusinessRuleException("\"" + book.getTitle() + "\" is available - check it out instead");
        }
        boolean alreadyQueued = reservations.findOpenByIsbn(normalized).stream()
                .anyMatch(r -> r.getPatronId().equals(patronId));
        if (alreadyQueued) {
            throw new BusinessRuleException(patron.getName() + " already has an open reservation for this title");
        }

        Reservation reservation = new Reservation(IdGenerator.next("RES"), normalized, patronId,
                LocalDateTime.now(clock));
        reservations.save(reservation);
        LOG.info(() -> "Reservation created: " + reservation + " (queue position "
                + reservations.findOpenByIsbn(normalized).size() + ")");
        return reservation;
    }

    public synchronized void cancel(String reservationId) {
        Reservation reservation = getReservation(reservationId);
        if (!reservation.isOpen()) {
            throw new BusinessRuleException("Reservation " + reservationId + " is already " + reservation.getStatus());
        }
        String heldCopyId = reservation.getHeldCopyId();
        boolean wasReady = reservation.getStatus() == ReservationStatus.READY;
        reservation.markCancelled();
        reservations.save(reservation);
        LOG.info(() -> "Reservation cancelled: " + reservation);

        if (wasReady) { // release the held copy so the next patron in the queue can have it
            BookCopy copy = copies.findById(heldCopyId).orElseThrow();
            copy.markAvailable();
            copies.save(copy);
            offerCopy(copy);
        }
    }

    /**
     * Called whenever a copy lands on a shelf (return, new stock, transfer arrival). If someone is waiting, the copy
     * is held for the first pending patron and listeners are notified.
     *
     * @return the reservation that now holds the copy, or empty if nobody was waiting
     */
    public synchronized Optional<Reservation> offerCopy(BookCopy copy) {
        if (!copy.isAvailable()) {
            return Optional.empty();
        }
        Optional<Reservation> next = reservations.findOpenByIsbn(copy.getIsbn()).stream()
                .filter(r -> r.getStatus() == ReservationStatus.PENDING).findFirst();
        if (next.isEmpty()) {
            return Optional.empty();
        }
        Reservation reservation = next.get();
        copy.markReservedFor(reservation.getPatronId());
        reservation.markReady(copy.getCopyId());
        copies.save(copy);
        reservations.save(reservation);
        LOG.info(() -> "Copy " + copy.getCopyId() + " held for reservation " + reservation);
        notifyListeners(reservation, copy);
        return next;
    }

    /** Marks the patron's READY reservation for this copy as fulfilled (called by checkout). */
    public synchronized void fulfill(String patronId, BookCopy copy) {
        reservations.findOpenByIsbn(copy.getIsbn()).stream()
                .filter(r -> r.getPatronId().equals(patronId) && copy.getCopyId().equals(r.getHeldCopyId()))
                .findFirst().ifPresent(r -> {
                    r.markFulfilled();
                    reservations.save(r);
                    LOG.info(() -> "Reservation fulfilled: " + r);
                });
    }

    public Reservation getReservation(String reservationId) {
        return reservations.findById(reservationId)
                .orElseThrow(() -> new EntityNotFoundException("Reservation", reservationId));
    }

    public List<Reservation> getQueue(String isbn) {
        return reservations.findOpenByIsbn(Validation.normalizeIsbn(isbn));
    }

    public List<Reservation> getReservationsForPatron(String patronId) {
        return reservations.findByPatron(patronId);
    }

    private void notifyListeners(Reservation reservation, BookCopy copy) {
        Patron patron = patrons.findById(reservation.getPatronId()).orElseThrow();
        Book book = books.findById(reservation.getIsbn()).orElseThrow();
        for (ReservationListener listener : listeners) {
            try {
                listener.onReservationReady(reservation, patron, book, copy);
            } catch (RuntimeException e) { // one faulty listener must not block the others
                LOG.log(java.util.logging.Level.SEVERE,
                        "Listener " + listener.getClass().getSimpleName() + " failed", e);
            }
        }
    }
}
