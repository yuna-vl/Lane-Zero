package com.lanezero.db;

/**
 * Thrown when registering with a username that already exists in the database.
 */
public class DuplicateUsernameException extends Exception {

    public DuplicateUsernameException(String message) {
        super(message);
    }

    public DuplicateUsernameException(String message, Throwable cause) {
        super(message, cause);
    }
}
