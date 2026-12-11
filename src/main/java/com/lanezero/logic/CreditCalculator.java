package com.lanezero.logic;

/**
 * Calculates race credit rewards from finish positions using plain numbers.
 */
public class CreditCalculator {

    public static final int BASE_CREDITS = 100;
    public static final int POSITION_STEP = 20;
    public static final int MIN_CREDITS = 10;

    /**
     * Returns the credits earned for a finish {@code position} in a race of
     * {@code totalCars} participants. Position {@code 0} (did not finish) returns {@code 0}.
     */
    public static int creditsFor(int position, int totalCars) {
        if (totalCars < 1) {
            throw new IllegalArgumentException("Total cars must be at least 1");
        }
        if (position <= 0) {
            return 0;
        }
        int raw = BASE_CREDITS - (position - 1) * POSITION_STEP;
        return Math.max(MIN_CREDITS, raw);
    }
}
