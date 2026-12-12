package com.lanezero.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

/**
 * Handles SQLite CRUD operations for the Player table using PreparedStatements.
 */
public class PlayerDAO {

    private static final String INSERT_SQL =
            "INSERT INTO Player (username, display_name, password_hash, salt, credits, created_at) " +
            "VALUES (?, ?, ?, ?, ?, ?)";

    private static final String FIND_BY_USERNAME_SQL =
            "SELECT id, username, display_name, password_hash, salt, credits, created_at " +
            "FROM Player WHERE username = ?";

    private static final String UPDATE_CREDITS_SQL =
            "UPDATE Player SET credits = ? WHERE id = ?";

    private final DatabaseManager databaseManager;

    public PlayerDAO() throws DatabaseException {
        this(DatabaseManager.getInstance());
    }

    public PlayerDAO(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    /**
     * Inserts a new player row and returns the Player with its generated database ID.
     */
    public Player insert(Player player) throws DuplicateUsernameException, DatabaseException {
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, player.getUsername());
            ps.setString(2, player.getDisplayName());
            ps.setString(3, player.getPasswordHash());
            ps.setString(4, player.getSalt());
            ps.setInt(5, player.getCredits());
            ps.setString(6, player.getCreatedAt());

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    player.setId(keys.getInt(1));
                }
            }
            return player;
        } catch (SQLException e) {
            if (isUniqueConstraintViolation(e)) {
                throw new DuplicateUsernameException("That username is already taken. Please choose another one.", e);
            }
            throw new DatabaseException("Could not create the player account. Please try again.", e);
        }
    }

    /**
     * Finds a player by exact username, returning empty if no matching row exists.
     */
    public Optional<Player> findByUsername(String username) throws DatabaseException {
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_BY_USERNAME_SQL)) {

            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Player player = new Player(
                            rs.getInt("id"),
                            rs.getString("username"),
                            rs.getString("display_name"),
                            rs.getString("password_hash"),
                            rs.getString("salt"),
                            rs.getInt("credits"),
                            rs.getString("created_at")
                    );
                    return Optional.of(player);
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not look up the player account. Please try again.", e);
        }
    }

    /**
     * Updates the credit balance for an existing player ID.
     */
    public void updateCredits(int playerId, int newCredits) throws DatabaseException {
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_CREDITS_SQL)) {

            ps.setInt(1, newCredits);
            ps.setInt(2, playerId);

            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new DatabaseException("Player account not found; credits were not updated.");
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not update player credits. Please try again.", e);
        }
    }

    private boolean isUniqueConstraintViolation(SQLException e) {
        String message = e.getMessage();
        return message != null && message.toUpperCase().contains("UNIQUE");
    }
}
