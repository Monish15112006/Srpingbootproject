package com.clinexa.hms.common.exception;

/**
 * Thrown when client input or a business rule check fails (mapped to HTTP 400).
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
