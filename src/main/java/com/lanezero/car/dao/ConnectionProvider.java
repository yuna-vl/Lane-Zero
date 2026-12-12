package com.lanezero.car.dao;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * PERSON 2 - integration hook, NOT a database manager.
 *
 * <p>My DAO never creates a database or opens its own file. It asks this provider for a
 * connection to the team's shared database. With Person 4's DatabaseManager the adapter is one line:
 * {@code ConnectionProvider p = () -> DatabaseManager.getInstance().getConnection();}
 * (adjust to the real method name).</p>
 *
 * <p>Ownership rule: by default the DAO does <b>not</b> close the connection, because a shared
 * singleton connection belongs to DatabaseManager. If the provider hands out a fresh connection per
 * call, override {@link #closeAfterUse()} to return true.</p>
 */
@FunctionalInterface
public interface ConnectionProvider {

    Connection getConnection() throws SQLException;

    default boolean closeAfterUse() {
        return false;
    }
}
