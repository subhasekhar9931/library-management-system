package com.library.model;

import java.time.LocalDateTime;

/** A patron's place in the queue for a title whose copies are all checked out. */
public class Reservation {
    private final String reservationId;
    private final String isbn;
    private final String patronId;
    private final LocalDateTime createdAt;
    private ReservationStatus status = ReservationStatus.PENDING;
    private String heldCopyId;

    public Reservation(String reservationId, String isbn, String patronId, LocalDateTime createdAt) {
        this.reservationId = reservationId;
        this.isbn = isbn;
        this.patronId = patronId;
        this.createdAt = createdAt;
    }

    public void markReady(String copyId) {
        this.status = ReservationStatus.READY;
        this.heldCopyId = copyId;
    }

    public void markPending() {
        this.status = ReservationStatus.PENDING;
        this.heldCopyId = null;
    }

    public void markFulfilled() {
        this.status = ReservationStatus.FULFILLED;
    }

    public void markCancelled() {
        this.status = ReservationStatus.CANCELLED;
    }

    public boolean isOpen() {
        return status == ReservationStatus.PENDING || status == ReservationStatus.READY;
    }

    public String getReservationId() {
        return reservationId;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getPatronId() {
        return patronId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public String getHeldCopyId() {
        return heldCopyId;
    }

    @Override
    public String toString() {
        return reservationId + " [isbn=" + isbn + ", patron=" + patronId + ", " + status + "]";
    }
}
