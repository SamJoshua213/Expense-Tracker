package com.samjoshuajs.expensetracker.exception;

/** Thrown when the request is well formed but the values do not make sense. Mapped to HTTP 400. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
