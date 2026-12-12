package com.lanezero.db;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

/**
 * Provides player registration, login, logout, and PBKDF2 password hashing.
 */
public class AuthService {

    private static final String HASH_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 120_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final int DEFAULT_CREDITS = 5000;
    private static final int MIN_USERNAME_LENGTH = 3;
    private static final int MAX_USERNAME_LENGTH = 20;
    private static final int MIN_PASSWORD_LENGTH = 6;

    private final PlayerDAO playerDAO;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService() throws DatabaseException {
        this(new PlayerDAO());
    }

    public AuthService(PlayerDAO playerDAO) {
        this.playerDAO = playerDAO;
    }

    /**
     * Validates inputs, hashes the password with a random salt, and saves a new player.
     */
    public Player register(String username, String displayName, String password)
            throws InvalidInputException, DuplicateUsernameException, DatabaseException {

        String cleanUsername = validateUsername(username);
        String cleanDisplayName = validateDisplayName(displayName);
        validatePassword(password);

        if (playerDAO.findByUsername(cleanUsername).isPresent()) {
            throw new DuplicateUsernameException("That username is already taken. Please choose another one.");
        }

        String salt = generateSalt();
        String passwordHash = hashPassword(password, salt);
        String createdAt = Instant.now().toString();

        Player newPlayer = new Player(
                cleanUsername,
                cleanDisplayName,
                passwordHash,
                salt,
                DEFAULT_CREDITS,
                createdAt
        );
        return playerDAO.insert(newPlayer);
    }

    /**
     * Verifies credentials and populates CurrentPlayer on success.
     */
    public Player login(String username, String password)
            throws InvalidInputException, InvalidLoginException, DatabaseException {

        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new InvalidInputException("Please enter both your username and password.");
        }

        String cleanUsername = username.trim();
        Optional<Player> playerOpt = playerDAO.findByUsername(cleanUsername);
        if (playerOpt.isEmpty()) {
            throw new InvalidLoginException("Invalid username or password.");
        }

        Player player = playerOpt.get();
        if (!verifyPassword(password, player.getSalt(), player.getPasswordHash())) {
            throw new InvalidLoginException("Invalid username or password.");
        }

        CurrentPlayer.set(player.getId(), player.getDisplayName(), player.getCredits());
        return player;
    }

    /**
     * Clears the active player session.
     */
    public void logout() {
        CurrentPlayer.clear();
    }

    /**
     * Generates a 16-byte random salt encoded as Base64.
     */
    public String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        secureRandom.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * Hashes a password with PBKDF2WithHmacSHA256 (120000 iterations, 256-bit key).
     */
    public String hashPassword(String password, String base64Salt) throws DatabaseException {
        byte[] saltBytes = Base64.getDecoder().decode(base64Salt);
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), saltBytes, ITERATIONS, KEY_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(HASH_ALGORITHM);
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new DatabaseException("Could not secure the password.", e);
        } finally {
            spec.clearPassword();
        }
    }

    /**
     * Checks a candidate password against a stored salt and hash using constant-time comparison.
     */
    public boolean verifyPassword(String password, String base64Salt, String expectedBase64Hash)
            throws DatabaseException {
        String actualHash = hashPassword(password, base64Salt);
        byte[] actualBytes = Base64.getDecoder().decode(actualHash);
        byte[] expectedBytes = Base64.getDecoder().decode(expectedBase64Hash);
        return MessageDigest.isEqual(actualBytes, expectedBytes);
    }

    private String validateUsername(String username) throws InvalidInputException {
        if (username == null || username.trim().isEmpty()) {
            throw new InvalidInputException("Username cannot be empty.");
        }
        String trimmed = username.trim();
        if (trimmed.length() < MIN_USERNAME_LENGTH || trimmed.length() > MAX_USERNAME_LENGTH) {
            throw new InvalidInputException("Username must be between 3 and 20 characters.");
        }
        for (int i = 0; i < trimmed.length(); i++) {
            if (Character.isWhitespace(trimmed.charAt(i))) {
                throw new InvalidInputException("Username cannot contain spaces.");
            }
        }
        return trimmed;
    }

    private String validateDisplayName(String displayName) throws InvalidInputException {
        if (displayName == null || displayName.trim().isEmpty()) {
            throw new InvalidInputException("Display name cannot be empty.");
        }
        return displayName.trim();
    }

    private void validatePassword(String password) throws InvalidInputException {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new InvalidInputException("Password must be at least 6 characters long.");
        }
    }
}
