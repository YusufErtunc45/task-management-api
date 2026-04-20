package com.taskmanagement.exception;

/**
 * Thrown when the caller is not allowed to perform an action (401/403-style).
 */
public class UnauthorizedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public UnauthorizedException(String message) {
        super(message);
    }
}
