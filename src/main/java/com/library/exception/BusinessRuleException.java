package com.library.exception;

/** Thrown when an operation is rejected by a lending / inventory rule (limit reached, copy unavailable, ...). */
public class BusinessRuleException extends LibraryException {
    private static final long serialVersionUID = 1L;

    public BusinessRuleException(String message) {
        super(message);
    }
}
