package com.lanezero.db;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

/**
 * Manages SQLite database connections and runs schema.sql on startup.
 */
public class DatabaseManager {

    private static final String DEFAULT_DB_URL = "jdbc:sqlite:lanezero.db";
    private static final String SCHEMA_RESOURCE = "/schema.sql";

    private static DatabaseManager instance;

    private final String jdbcUrl;

    private DatabaseManager(String jdbcUrl) throws DatabaseException {
        this.jdbcUrl = jdbcUrl;
        initializeSchema();
    }

    /**
     * Returns the shared singleton DatabaseManager backed by lanezero.db.
     */
    public static synchronized DatabaseManager getInstance() throws DatabaseException {
        if (instance == null) {
            instance = new DatabaseManager(DEFAULT_DB_URL);
        }
        return instance;
    }

    /**
     * Creates an isolated DatabaseManager pointing at a temporary database file for tests.
     */
    public static DatabaseManager createForTesting(String databaseFilePath) throws DatabaseException {
        return new DatabaseManager("jdbc:sqlite:" + databaseFilePath);
    }

    /**
     * Opens a new connection to the configured SQLite database.
     */
    public Connection getConnection() throws DatabaseException {
        try {
            return DriverManager.getConnection(jdbcUrl);
        } catch (SQLException e) {
            throw new DatabaseException("Could not open the player database.", e);
        }
    }

    /**
     * Reads schema.sql from classpath resources and executes its DDL statements.
     */
    private void initializeSchema() throws DatabaseException {
        String schemaSql = loadSchemaSql();
        String[] statements = schemaSql.split(";");

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            for (String rawStatement : statements) {
                String sql = stripLineComments(rawStatement).trim();
                if (!sql.isEmpty()) {
                    stmt.execute(sql);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to initialize the database schema.", e);
        }
    }

    private String loadSchemaSql() throws DatabaseException {
        InputStream stream = DatabaseManager.class.getResourceAsStream(SCHEMA_RESOURCE);
        if (stream == null) {
            throw new DatabaseException("Database schema file (schema.sql) could not be found.");
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            return reader.lines().collect(Collectors.joining("\n"));
        } catch (IOException e) {
            throw new DatabaseException("Could not read database schema file (schema.sql).", e);
        }
    }

    private String stripLineComments(String sql) {
        StringBuilder cleaned = new StringBuilder();
        for (String line : sql.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.startsWith("--")) {
                cleaned.append(line).append('\n');
            }
        }
        return cleaned.toString();
    }
}
