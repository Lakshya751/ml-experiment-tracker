package com.mltracker.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Centralized exception handling for all REST controllers.
 *
 * @RestControllerAdvice intercepts exceptions thrown by any @Controller or @RestController.
 * Without this, Spring returns a generic error page or default JSON with limited context.
 *
 * Design goals:
 * 1. Consistent error response shape across all endpoints
 * 2. Informative messages without leaking internal implementation details
 * 3. Proper HTTP status codes that communicate the nature of the error
 * 4. Field-level validation errors for developer-friendly feedback
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Standard error response body.
     * Using a Java record for immutability and conciseness.
     */
    public record ErrorResponse(
            int status,
            String error,
            String message,
            LocalDateTime timestamp,
            Map<String, String> fieldErrors
    ) {}

    /**
     * 404 Not Found — experiment doesn't exist.
     */
    @ExceptionHandler(ExperimentNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ExperimentNotFoundException ex) {
        log.warn("Experiment not found: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(
                        404, "Not Found", ex.getMessage(), LocalDateTime.now(), null
                ));
    }

    /**
     * 409 Conflict — duplicate experiment name.
     */
    @ExceptionHandler(DuplicateExperimentException.class)
    public ResponseEntity<ErrorResponse> handleDuplicate(DuplicateExperimentException ex) {
        log.warn("Duplicate experiment: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(
                        409, "Conflict", ex.getMessage(), LocalDateTime.now(), null
                ));
    }

    /**
     * 400 Bad Request — @Valid annotation failed on a request body field.
     * Returns a map of fieldName → errorMessage for each invalid field.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String message = error.getDefaultMessage();
            fieldErrors.put(fieldName, message);
        });

        log.warn("Validation failed: {}", fieldErrors);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(
                        400, "Validation Failed",
                        "One or more fields failed validation. See fieldErrors for details.",
                        LocalDateTime.now(),
                        fieldErrors
                ));
    }

    /**
     * 400 Bad Request — invalid type in path variable or query param (e.g., invalid UUID).
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String message = String.format(
                "Parameter '%s' has invalid value '%s'. Expected type: %s",
                ex.getName(),
                ex.getValue(),
                ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown"
        );
        log.warn("Type mismatch: {}", message);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(400, "Bad Request", message, LocalDateTime.now(), null));
    }

    /**
     * 400 Bad Request — invalid status transition attempted.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        log.warn("Illegal argument: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(
                        400, "Bad Request", ex.getMessage(), LocalDateTime.now(), null
                ));
    }

    /**
     * 500 Internal Server Error — catch-all for unexpected exceptions.
     * Deliberately vague in the response to avoid leaking implementation details.
     * Full stack trace is logged for debugging.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        log.error("Unexpected error occurred: {}", ex.getMessage(), ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse(
                        500,
                        "Internal Server Error",
                        "An unexpected error occurred. Please try again or contact support.",
                        LocalDateTime.now(),
                        null
                ));
    }
}
