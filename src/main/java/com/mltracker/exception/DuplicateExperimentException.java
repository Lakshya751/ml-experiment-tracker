package com.mltracker.exception;

/**
 * Thrown when attempting to create an experiment with a name that already exists.
 * Mapped to HTTP 409 Conflict by GlobalExceptionHandler.
 *
 * 409 Conflict is more precise than 400 Bad Request here because the request
 * itself is well-formed — the problem is a conflict with current server state.
 */
public class DuplicateExperimentException extends RuntimeException {

    public DuplicateExperimentException(String message) {
        super(message);
    }

    public DuplicateExperimentException(String message, Throwable cause) {
        super(message, cause);
    }
}
