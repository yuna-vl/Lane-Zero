package com.lanezero.car;

/** PERSON 2. Upgrade categories a player can buy for an owned car (levels 0..MAX_LEVEL). */
public enum UpgradeType {
    /** +4% top speed and +6% acceleration per level. */
    ENGINE("Engine", 400),
    /** +8% braking force per level. */
    BRAKES("Brakes", 300),
    /** +6% grip and +3% steering rate per level. */
    TYRES("Tyres", 350),
    /** +10% nitro tank (longer boost) per level. Used by ArcadeMode. */
    NITRO("Nitro", 450);

    public static final int MAX_LEVEL = 5;

    private final String displayName;
    private final int baseCost;

    UpgradeType(String displayName, int baseCost) {
        this.displayName = displayName;
        this.baseCost = baseCost;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Credits needed to go from {@code currentLevel} to {@code currentLevel + 1}. */
    public int costForNextLevel(int currentLevel) {
        if (currentLevel < 0 || currentLevel >= MAX_LEVEL) {
            throw new IllegalArgumentException("No next level from " + currentLevel);
        }
        return baseCost * (currentLevel + 1);
    }

    /** Case-insensitive lookup used by the Upgradeable String-based contract. */
    public static UpgradeType fromName(String name) {
        if (name == null) {
            throw new IllegalArgumentException("Upgrade type must not be null");
        }
        try {
            return valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown upgrade type: " + name, e);
        }
    }
}
