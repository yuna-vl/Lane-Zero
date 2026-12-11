package com.lanezero.logic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CheckpointManagerTest {

    private CheckpointManager createFourCheckpointTrack() {
        double[] xs = { 0, 100, 200, 300 };
        double[] ys = { 0, 0, 0, 0 };
        double[] ws = { 20, 20, 20, 20 };
        double[] hs = { 20, 20, 20, 20 };
        return new CheckpointManager(4, xs, ys, ws, hs);
    }

    @Test
    void startsAtIndexZeroAndLapZero() {
        CheckpointManager manager = createFourCheckpointTrack();
        assertEquals(0, manager.getNextIndex());
        assertEquals(0, manager.getLapCount());
    }

    @Test
    void touchingCheckpointsZeroOneTwoInOrderAdvancesIndexToThree() {
        CheckpointManager manager = createFourCheckpointTrack();

        manager.update(5, 5, 10, 10);
        manager.update(105, 5, 10, 10);
        manager.update(205, 5, 10, 10);

        assertEquals(3, manager.getNextIndex());
        assertEquals(0, manager.getLapCount());
    }

    @Test
    void skippingCheckpointOneAndTouchingTwoDoesNotAdvance() {
        CheckpointManager manager = createFourCheckpointTrack();

        manager.update(5, 5, 10, 10);
        manager.update(205, 5, 10, 10);

        assertEquals(1, manager.getNextIndex());
        assertEquals(0, manager.getLapCount());
    }

    @Test
    void touchingCheckpointZeroAfterPartialLapDoesNotCountAsLap() {
        CheckpointManager manager = createFourCheckpointTrack();

        manager.update(5, 5, 10, 10);
        manager.update(105, 5, 10, 10);
        manager.update(5, 5, 10, 10);

        assertEquals(2, manager.getNextIndex());
        assertEquals(0, manager.getLapCount());
    }

    @Test
    void completingFullLapIncrementsLapCountToOne() {
        CheckpointManager manager = createFourCheckpointTrack();

        manager.update(5, 5, 10, 10);
        manager.update(105, 5, 10, 10);
        manager.update(205, 5, 10, 10);
        manager.update(305, 5, 10, 10);
        assertEquals(0, manager.getLapCount());

        manager.update(5, 5, 10, 10);
        assertEquals(1, manager.getLapCount());
        assertEquals(1, manager.getNextIndex());
    }

    @Test
    void twoFullLapsGiveLapCountOfTwo() {
        CheckpointManager manager = createFourCheckpointTrack();

        // Lap 1: 0 -> 1 -> 2 -> 3 -> 0
        manager.update(5, 5, 10, 10);
        manager.update(105, 5, 10, 10);
        manager.update(205, 5, 10, 10);
        manager.update(305, 5, 10, 10);
        manager.update(5, 5, 10, 10);

        // Lap 2: 1 -> 2 -> 3 -> 0
        manager.update(105, 5, 10, 10);
        manager.update(205, 5, 10, 10);
        manager.update(305, 5, 10, 10);
        manager.update(5, 5, 10, 10);

        assertEquals(2, manager.getLapCount());
        assertEquals(1, manager.getNextIndex());
    }

    @Test
    void rejectsFewerThanTwoCheckpoints() {
        assertThrows(IllegalArgumentException.class, () -> new CheckpointManager(
                1, new double[] { 0 }, new double[] { 0 }, new double[] { 10 }, new double[] { 10 }));
    }
}
