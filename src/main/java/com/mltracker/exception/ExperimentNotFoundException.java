package com.mltracker.exception;

/**
 * Thrown when a requested experiment does not exist in the database.
 * Mapped to HTTP 404 Not Found by GlobalExceptionHandler.
 *
 * Extends RuntimeException (unchecked) so callers don't need to declare
 * throws clauses — it propagates naturally to the exception handler.
 */
public class ExperimentNotFoundException extends RuntimeException {

    public ExperimentNotFoundException(String message) {
        super(message);
    }

    public ExperimentNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
