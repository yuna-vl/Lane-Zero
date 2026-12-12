package com.lanezero.db;

/**
 * Thrown when a login attempt fails due to an unknown username or wrong password.
 */
public class InvalidLoginException extends Exception {

    public InvalidLoginException(String message) {
        super(message);
    }

    public InvalidLoginException(String message, Throwable cause) {
        super(message, cause);
    }
}
