package com.lanezero.logic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EffectsManagerTest {

    @Test
    void driftingCarSpawnsSkidMarkEvenWithFullGrip() {
        assertTrue(EffectsManager.shouldSpawnSkidMark(1.0, 5.0, true));
    }

    @Test
    void lowGripAtSpeedSpawnsSkidMarkButSlowCarDoesNot() {
        assertTrue(EffectsManager.shouldSpawnSkidMark(0.4, 25.0, false));
        assertFalse(EffectsManager.shouldSpawnSkidMark(0.4, 2.0, false));
        assertFalse(EffectsManager.shouldSpawnSkidMark(1.0, 50.0, false));
    }

    @Test
    void smokeIsZeroBelowStartWearAndOneAtFullWear() {
        assertEquals(0.0, EffectsManager.smokeIntensity(0.5), 0.0001);
        assertEquals(0.0, EffectsManager.smokeIntensity(EffectsManager.SMOKE_START_WEAR), 0.0001);
        assertEquals(0.5, EffectsManager.smokeIntensity(0.85), 0.0001);
        assertEquals(1.0, EffectsManager.smokeIntensity(1.0), 0.0001);
    }

    @Test
    void shadowOffsetHasLengthShadowDistanceOppositeToHeading() {
        double[] headings = { 0.0, 45.0, 90.0, 180.0, 270.0 };
        for (double heading : headings) {
            double[] offset = EffectsManager.shadowOffset(heading);
            double length = Math.hypot(offset[0], offset[1]);
            assertEquals(EffectsManager.SHADOW_DISTANCE, length, 0.0001);
        }

        double[] zeroHeadingOffset = EffectsManager.shadowOffset(0.0);
        assertEquals(-EffectsManager.SHADOW_DISTANCE, zeroHeadingOffset[0], 0.0001);
        assertEquals(0.0, zeroHeadingOffset[1], 0.0001);
    }
}
