package com.clinexa.hms.common.exception;

/**
 * Thrown when an operation conflicts with existing state or uniqueness rules (mapped to HTTP 409).
 */
public class ResourceConflictException extends RuntimeException {

    public ResourceConflictException(String message) {
        super(message);
    }
}
