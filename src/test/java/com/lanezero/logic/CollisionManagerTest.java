package com.lanezero.logic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CollisionManagerTest {

    @Test
    void noOverlapWhenFarApart() {
        assertFalse(CollisionManager.overlaps(0, 0, 10, 10, 50, 50, 10, 10));
    }

    @Test
    void edgeTouchingIsNotOverlap() {
        assertFalse(CollisionManager.overlaps(0, 0, 10, 10, 10, 0, 10, 10));
    }

    @Test
    void partialOverlapIsDetected() {
        assertTrue(CollisionManager.overlaps(0, 0, 10, 10, 5, 5, 10, 10));
    }

    @Test
    void oneBoxInsideAnotherIsOverlap() {
        assertTrue(CollisionManager.overlaps(0, 0, 100, 100, 40, 40, 10, 10));
    }

    @Test
    void bounceSeparatesOverlappingBoxesOnShallowAxis() {
        double[] result = CollisionManager.bounce(0, 0, 10, 10, 8, 0, 10, 10);
        assertEquals(-2.0, result[0], 0.0001);
    }

    @Test
    void headOnHitReducesSpeed() {
        double[] result = CollisionManager.bounceSpeeds(20.0, 20.0);
        assertTrue(result[0] < 20.0);
    }

    @Test
    void bounceOnYAxisWhenYIsShallower() {
        // A is above B, overlapping by 2 on y. A should move up by 2.
        double[] result = CollisionManager.bounce(0, 0, 10, 10, 0, 8, 10, 10);
        assertEquals(0.0, result[0], 0.0001);
        assertEquals(-2.0, result[1], 0.0001);
    }

    @Test
    void bounceRightWhenABIsOnTheRight() {
        // A is right of B, overlapping by 2 on x. A should move right by 2.
        double[] result = CollisionManager.bounce(8, 0, 10, 10, 0, 0, 10, 10);
        assertEquals(10.0, result[0], 0.0001);
        assertEquals(0.0, result[1], 0.0001);
    }

}