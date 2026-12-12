package com.lanezero.db;

/**
 * Thrown when a database operation fails or schema initialization cannot complete.
 */
public class DatabaseException extends Exception {

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
