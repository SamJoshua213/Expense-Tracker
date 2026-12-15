package com.samjoshuajs.expensetracker.exception;

/** Thrown when an id does not exist. Mapped to HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException forTransaction(Long id) {
        return new ResourceNotFoundException("No transaction found with id " + id);
    }

    public static ResourceNotFoundException forBudget(Long id) {
        return new ResourceNotFoundException("No budget found with id " + id);
    }
}
