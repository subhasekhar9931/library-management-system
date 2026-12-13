package com.library.exception;

/** Thrown when an entity with the same identity already exists. */
public class DuplicateEntityException extends LibraryException {
    private static final long serialVersionUID = 1L;

    public DuplicateEntityException(String entity, String id) {
        super(entity + " already exists: " + id);
    }
}
