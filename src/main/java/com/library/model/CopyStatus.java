package com.library.model;

/** Lifecycle state of a physical {@link BookCopy}. */
public enum CopyStatus {
    AVAILABLE,
    BORROWED,
    /** Returned and being held for a patron who reserved the title. */
    RESERVED,
    /** Moving between branches. */
    IN_TRANSIT
}
