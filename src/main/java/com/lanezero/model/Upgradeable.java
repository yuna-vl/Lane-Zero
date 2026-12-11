package com.lanezero.model;

/**
 * Contract for vehicles or components that support stat upgrades.
 * <p>DRAFT: team to confirm in week 3.</p>
 */
public interface Upgradeable {

    /**
     * Attempts to apply one level of the given upgrade type.
     *
     * @param upgradeType identifier of the upgrade (e.g. engine, tyre, handling)
     * @return {@code true} if the upgrade was applied
     */
    boolean applyUpgrade(String upgradeType);

    /**
     * Returns the current level for the given upgrade type.
     *
     * @param upgradeType identifier of the upgrade
     * @return current upgrade level
     */
    int getUpgradeLevel(String upgradeType);
}
