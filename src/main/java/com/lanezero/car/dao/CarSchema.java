package com.lanezero.car.dao;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.PreparedStatement;

/**
 * PERSON 2. Installs ONLY the Car, Player_Car and Upgrade tables (+ the 3 seed cars) into the
 * shared database. Idempotent. Call once at start-up after Person 4's DatabaseManager has created
 * the Player table, e.g. {@code CarSchema.install(connection)}.
 */
public final class CarSchema {

    public static final String RESOURCE = "/db/schema.sql";

    private CarSchema() {
    }

    public static void install(Connection connection) throws SQLException {
        String script = readScript();
        boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            for (String sql : split(script)) {
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.execute();
                }
            }
            connection.commit();
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(previousAutoCommit);
        }
    }

    static String[] split(String script) {
        StringBuilder cleaned = new StringBuilder();
        for (String line : script.split("\\R")) {
            if (!line.trim().startsWith("--")) {
                cleaned.append(line).append('\n');
            }
        }
        return java.util.Arrays.stream(cleaned.toString().split(";"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toArray(String[]::new);
    }

    private static String readScript() throws SQLException {
        try (InputStream in = CarSchema.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new SQLException("Missing resource " + RESOURCE);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new SQLException("Cannot read " + RESOURCE, e);
        }
    }
}
