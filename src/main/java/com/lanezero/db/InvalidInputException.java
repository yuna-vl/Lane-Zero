package com.lanezero.db;

/**
 * Thrown when user-provided registration or login fields fail validation rules.
 */
public class InvalidInputException extends Exception {

    public InvalidInputException(String message) {
        super(message);
    }

    public InvalidInputException(String message, Throwable cause) {
        super(message, cause);
    }
}
