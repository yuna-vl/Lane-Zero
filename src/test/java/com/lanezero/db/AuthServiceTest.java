package com.lanezero.db;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for PBKDF2 hashing, player registration, login, and DAO operations.
 */
class AuthServiceTest {

    @TempDir
    Path tempDir;

    private PlayerDAO playerDAO;
    private AuthService authService;

    @BeforeEach
    void setUp() throws DatabaseException {
        CurrentPlayer.clear();
        Path tempDb = tempDir.resolve("test-lanezero.db");
        DatabaseManager dbManager = DatabaseManager.createForTesting(tempDb.toString());
        playerDAO = new PlayerDAO(dbManager);
        authService = new AuthService(playerDAO);
    }

    @AfterEach
    void tearDown() {
        CurrentPlayer.clear();
    }

    @Test
    void samePasswordProducesDifferentSaltsAndHashes() throws DatabaseException {
        String salt1 = authService.generateSalt();
        String salt2 = authService.generateSalt();

        String hash1 = authService.hashPassword("secret123", salt1);
        String hash2 = authService.hashPassword("secret123", salt2);

        assertNotEquals(salt1, salt2);
        assertNotEquals(hash1, hash2);
    }

    @Test
    void correctPasswordVerifiesAndWrongPasswordFails() throws DatabaseException {
        String salt = authService.generateSalt();
        String hash = authService.hashPassword("turboBoost99", salt);

        assertTrue(authService.verifyPassword("turboBoost99", salt, hash));
        assertFalse(authService.verifyPassword("wrongPassword", salt, hash));
    }

    @Test
    void registerPersistsPlayerWithDefaultCreditsAndHashedPassword()
            throws InvalidInputException, DuplicateUsernameException, DatabaseException {
        Player registered = authService.register("racer01", "Alex", "fastCar21");

        assertTrue(registered.getId() > 0);
        assertEquals("racer01", registered.getUsername());
        assertEquals("Alex", registered.getDisplayName());
        assertEquals(5000, registered.getCredits());
        assertNotEquals("fastCar21", registered.getPasswordHash());

        Optional<Player> found = playerDAO.findByUsername("racer01");
        assertTrue(found.isPresent());
        assertEquals(registered.getId(), found.get().getId());
    }

    @Test
    void registerRejectsInvalidInput() {
        assertThrows(InvalidInputException.class,
                () -> authService.register("ab", "Alex", "secret1"));
        assertThrows(InvalidInputException.class,
                () -> authService.register("this_username_is_way_too_long", "Alex", "secret1"));
        assertThrows(InvalidInputException.class,
                () -> authService.register("validUser", "Alex", "12345"));
    }

    @Test
    void registerDuplicateUsernameThrowsException()
            throws InvalidInputException, DuplicateUsernameException, DatabaseException {
        authService.register("driverOne", "Driver One", "pass1234");

        assertThrows(DuplicateUsernameException.class,
                () -> authService.register("driverOne", "Another Name", "pass5678"));
    }

    @Test
    void loginSuccessPopulatesCurrentPlayerAndLogoutClearsIt()
            throws InvalidInputException, DuplicateUsernameException, InvalidLoginException, DatabaseException {
        Player created = authService.register("apex99", "Maya", "apexPass1");

        Player loggedIn = authService.login("apex99", "apexPass1");

        assertEquals(created.getId(), loggedIn.getId());
        assertTrue(CurrentPlayer.isLoggedIn());
        assertEquals(created.getId(), CurrentPlayer.getId());
        assertEquals("Maya", CurrentPlayer.getName());
        assertEquals(5000, CurrentPlayer.getCredits());

        authService.logout();
        assertFalse(CurrentPlayer.isLoggedIn());
        assertEquals(0, CurrentPlayer.getId());
    }

    @Test
    void loginWithWrongPasswordOrUnknownUserFails()
            throws InvalidInputException, DuplicateUsernameException, DatabaseException {
        authService.register("nova77", "Nova", "correctPass");

        assertThrows(InvalidLoginException.class,
                () -> authService.login("nova77", "wrongPass"));
        assertThrows(InvalidLoginException.class,
                () -> authService.login("unknownUser", "correctPass"));
        assertFalse(CurrentPlayer.isLoggedIn());
    }

    @Test
    void updateCreditsPersistsNewBalance()
            throws InvalidInputException, DuplicateUsernameException, DatabaseException {
        Player created = authService.register("driftKing", "Sam", "drift123");

        playerDAO.updateCredits(created.getId(), 7500);

        Optional<Player> updated = playerDAO.findByUsername("driftKing");
        assertTrue(updated.isPresent());
        assertEquals(7500, updated.get().getCredits());
    }
}
