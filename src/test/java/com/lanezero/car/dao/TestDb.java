package com.lanezero.car.dao;

import com.lanezero.car.service.CreditsGateway;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * TEST FIXTURE ONLY. Stands in for Person 4's DatabaseManager/Player table/credits so my DAO and service can be
 * tested; none of this ships in the production source tree.
 */
public final class TestDb {

    public final Connection connection;

    public TestDb() throws SQLException {
        connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            st.execute("CREATE TABLE Player (player_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "username TEXT NOT NULL, credits INTEGER NOT NULL DEFAULT 0)");
        }
        CarSchema.install(connection);
    }

    public ConnectionProvider provider() {
        return () -> connection;
    }

    public int addPlayer(String name, int credits) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO Player (username, credits) VALUES (?, ?)")) {
            ps.setString(1, name);
            ps.setInt(2, credits);
            ps.executeUpdate();
        }
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    public int credits(int playerId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT credits FROM Player WHERE player_id = ?")) {
            ps.setInt(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    public int count(String table) throws SQLException {
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** Fake of the wallet Person 4 will provide: works on the connection it is handed (same transaction). */
    public CreditsGateway gateway() {
        return new CreditsGateway() {
            @Override
            public int getCredits(int playerId) throws SQLException {
                return credits(playerId);
            }

            @Override
            public boolean tryDeduct(Connection c, int playerId, int amount) throws SQLException {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE Player SET credits = credits - ? WHERE player_id = ? AND credits >= ?")) {
                    ps.setInt(1, amount);
                    ps.setInt(2, playerId);
                    ps.setInt(3, amount);
                    return ps.executeUpdate() == 1;
                }
            }
        };
    }
}
