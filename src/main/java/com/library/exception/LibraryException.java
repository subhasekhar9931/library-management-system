package com.library.exception;

/** Base type for every business-rule violation raised by the library domain. */
public class LibraryException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public LibraryException(String message) {
        super(message);
    }
}
