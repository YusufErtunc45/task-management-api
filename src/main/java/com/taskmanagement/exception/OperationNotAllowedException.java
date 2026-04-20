package com.taskmanagement.exception;

/**
 * Thrown for illegal state transitions or forbidden operations.
 */
public class OperationNotAllowedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public OperationNotAllowedException(String message) {
        super(message);
    }
}
