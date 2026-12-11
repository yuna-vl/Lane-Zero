package com.lanezero.logic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CreditCalculatorTest {

    @Test
    void firstAndSecondOfFourCarsReceiveExpectedCredits() {
        assertEquals(100, CreditCalculator.creditsFor(1, 4));
        assertEquals(80, CreditCalculator.creditsFor(2, 4));
    }

    @Test
    void lowPositionHitsMinimumFloorOfTen() {
        assertEquals(10, CreditCalculator.creditsFor(6, 8));
        assertEquals(10, CreditCalculator.creditsFor(8, 8));
    }

    @Test
    void positionZeroGivesZeroCredits() {
        assertEquals(0, CreditCalculator.creditsFor(0, 4));
    }
}
