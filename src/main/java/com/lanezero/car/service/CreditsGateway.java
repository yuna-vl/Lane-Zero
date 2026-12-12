package com.lanezero.car.service;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * PERSON 2 - integration hook for Person 4's player data.
 *
 * <p>The Garage needs a spendable balance, but the Player table and PlayerDAO belong to Person 4, so
 * Person 2 does not invent a wallet column. Person 4 (or whoever owns the player record) implements
 * this tiny port on top of the real Player storage. See PERSON2_INTEGRATION_GUIDE.md.</p>
 */
public interface CreditsGateway {

    /** Current spendable credits of the player. */
    int getCredits(int playerId) throws SQLException;

    /**
     * Deducts {@code amount} if the balance is sufficient, using the GIVEN connection so the deduction is part
     * of GarageService's transaction (buying/upgrading is one transaction; if the garage row cannot be written
     * the deduction is rolled back with it). Must not commit, roll back or close {@code connection}.
     * @return true if deducted, false if the player cannot afford it
     */
    boolean tryDeduct(Connection connection, int playerId, int amount) throws SQLException;
}
