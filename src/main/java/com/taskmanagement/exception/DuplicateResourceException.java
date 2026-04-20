package com.taskmanagement.exception;

/**
 * Thrown when creating or linking a resource that already exists.
 */
public class DuplicateResourceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DuplicateResourceException(String message) {
        super(message);
    }
}
