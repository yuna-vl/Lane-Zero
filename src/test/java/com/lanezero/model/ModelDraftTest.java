package com.lanezero.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelDraftTest {

    @Test
    void inputCommandAndPlayerSessionStoreValues() {
        InputCommand cmd = new InputCommand(0.8, 0.0, -0.25, true);
        PlayerSession session = new PlayerSession(1, "Driver1", 500);

        assertEquals(0.8, cmd.throttle());
        assertTrue(cmd.nitro());
        assertEquals("Driver1", session.name());
        assertEquals(500, session.credits());
    }
}
