package com.lanezero.db;

// TEMP: replace later if team standardizes session state on com.lanezero.model.PlayerSession

/**
 * Holds the currently logged-in player's session details (id, name, credits).
 */
public final class CurrentPlayer {

    private static int id;
    private static String name;
    private static int credits;
    private static boolean loggedIn;

    private CurrentPlayer() {
    }

    /**
     * Stores the authenticated player's details after a successful login.
     */
    public static void set(int playerId, String playerName, int playerCredits) {
        id = playerId;
        name = playerName;
        credits = playerCredits;
        loggedIn = true;
    }

    /**
     * Clears the current player session on logout.
     */
    public static void clear() {
        id = 0;
        name = null;
        credits = 0;
        loggedIn = false;
    }

    public static boolean isLoggedIn() {
        return loggedIn;
    }

    public static int getId() {
        return id;
    }

    public static String getName() {
        return name;
    }

    public static int getCredits() {
        return credits;
    }

    public static void setCredits(int newCredits) {
        if (loggedIn) {
            credits = newCredits;
        }
    }
}
