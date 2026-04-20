package com.taskmanagement.exception;

/**
 * Thrown for invalid input or business validation failures (400-style).
 */
public class BadRequestException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BadRequestException(String message) {
        super(message);
    }
}
