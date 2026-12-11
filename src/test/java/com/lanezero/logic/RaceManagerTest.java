package com.lanezero.logic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RaceManagerTest {

    private static final double[] XS = { 0, 100, 200 };
    private static final double[] YS = { 0, 0, 0 };
    private static final double[] WS = { 20, 20, 20 };
    private static final double[] HS = { 20, 20, 20 };

    private RaceManager createRace(int cars, int laps) {
        return new RaceManager(cars, laps, XS.length, XS, YS, WS, HS);
    }

    private void completeLap(RaceManager race, int car, boolean firstLap) {
        if (firstLap) {
            race.update(car, 5, 5, 10, 10);
        }
        race.update(car, 105, 5, 10, 10);
        race.update(car, 205, 5, 10, 10);
        race.update(car, 5, 5, 10, 10);
    }

    @Test
    void singleCarCompletingRequiredLapsFinishesAtPositionOne() {
        RaceManager race = createRace(1, 2);

        completeLap(race, 0, true);
        assertEquals(0, race.getPosition(0));
        assertFalse(race.isRaceOver());

        completeLap(race, 0, false);
        assertEquals(1, race.getPosition(0));
        assertTrue(race.isRaceOver());
    }

    @Test
    void twoCarsReceiveFinishPositionsInOrderOfCompletion() {
        RaceManager race = createRace(2, 1);

        completeLap(race, 1, true);
        assertEquals(1, race.getPosition(1));
        assertEquals(0, race.getPosition(0));

        completeLap(race, 0, true);
        assertEquals(2, race.getPosition(0));
        assertTrue(race.isRaceOver());
    }

    @Test
    void unfinishedCarReturnsPositionZero() {
        RaceManager race = createRace(2, 1);
        race.update(0, 5, 5, 10, 10);

        assertEquals(0, race.getPosition(0));
        assertEquals(0, race.getPosition(1));
    }

    @Test
    void raceIsNotOverUntilEveryCarFinishes() {
        RaceManager race = createRace(3, 1);

        completeLap(race, 0, true);
        assertFalse(race.isRaceOver());

        completeLap(race, 1, true);
        assertFalse(race.isRaceOver());

        completeLap(race, 2, true);
        assertTrue(race.isRaceOver());
    }

    @Test
    void updatesAfterCarFinishesDoNotChangeItsPosition() {
        RaceManager race = createRace(2, 1);

        completeLap(race, 0, true);
        assertEquals(1, race.getPosition(0));

        completeLap(race, 0, false);
        completeLap(race, 1, true);

        assertEquals(1, race.getPosition(0));
        assertEquals(2, race.getPosition(1));
    }
}
