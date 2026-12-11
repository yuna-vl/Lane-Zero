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
}