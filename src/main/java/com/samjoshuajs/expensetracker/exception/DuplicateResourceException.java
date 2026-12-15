package com.samjoshuajs.expensetracker.exception;

/** Thrown when the thing already exists, such as a budget for the same category and month. Mapped to HTTP 409. */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
