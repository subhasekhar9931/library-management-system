package com.library.model;

public enum ReservationStatus {
    /** Waiting in the queue for a copy to be returned. */
    PENDING,
    /** A copy is being held for the patron; they have been notified. */
    READY,
    /** The patron checked out the held copy. */
    FULFILLED,
    CANCELLED
}
