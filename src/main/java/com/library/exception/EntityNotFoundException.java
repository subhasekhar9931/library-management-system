package com.library.exception;

/** Thrown when a book, copy, patron, branch, loan or reservation cannot be found. */
public class EntityNotFoundException extends LibraryException {
    private static final long serialVersionUID = 1L;

    public EntityNotFoundException(String entity, String id) {
        super(entity + " not found: " + id);
    }
}
