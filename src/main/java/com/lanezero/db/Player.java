package com.lanezero.db;

/**
 * Represents a player record stored in the SQLite Player table.
 */
public class Player {

    private int id;
    private String username;
    private String displayName;
    private String passwordHash;
    private String salt;
    private int credits;
    private String createdAt;

    /**
     * Creates a new Player before it has been inserted into the database.
     */
    public Player(String username, String displayName, String passwordHash, String salt, int credits, String createdAt) {
        this(0, username, displayName, passwordHash, salt, credits, createdAt);
    }

    /**
     * Creates a Player loaded from the database with an assigned ID.
     */
    public Player(int id, String username, String displayName, String passwordHash, String salt, int credits, String createdAt) {
        this.id = id;
        this.username = username;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.credits = credits;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getSalt() {
        return salt;
    }

    public int getCredits() {
        return credits;
    }

    public void setCredits(int credits) {
        this.credits = credits;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
