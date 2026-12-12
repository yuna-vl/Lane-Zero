package com.lanezero.car.service;

import static org.junit.jupiter.api.Assertions.*;

import com.lanezero.car.service.GameSettings.GraphicsQuality;
import org.junit.jupiter.api.Test;

class GameSettingsTest {

    @Test
    void defaultsWhenNothingStored() {
        GameSettings s = new GameSettings(new InMemorySettingsStore());
        assertEquals(0.8, s.getMasterVolume());
        assertEquals(GraphicsQuality.MEDIUM, s.getGraphicsQuality());
        assertFalse(s.isShowFps());
    }

    @Test
    void saveThenLoadRoundTrips() {
        InMemorySettingsStore store = new InMemorySettingsStore();
        GameSettings s = new GameSettings(store);
        s.setMasterVolume(0.3);
        s.setGraphicsQuality(GraphicsQuality.HIGH);
        s.setShowFps(true);
        s.setFullscreen(true);
        s.save();
        GameSettings again = new GameSettings(store);
        assertEquals(0.3, again.getMasterVolume());
        assertEquals(GraphicsQuality.HIGH, again.getGraphicsQuality());
        assertTrue(again.isShowFps());
        assertTrue(again.isFullscreen());
    }

    @Test
    void unsavedChangesAreNotPersisted() {
        InMemorySettingsStore store = new InMemorySettingsStore();
        GameSettings s = new GameSettings(store);
        s.setSfxVolume(0.1);
        assertEquals(0.8, new GameSettings(store).getSfxVolume());
    }

    @Test
    void volumesAreClamped() {
        GameSettings s = new GameSettings(new InMemorySettingsStore());
        s.setMasterVolume(5);
        s.setMusicVolume(-1);
        s.setSfxVolume(Double.NaN);
        assertEquals(1.0, s.getMasterVolume());
        assertEquals(0.0, s.getMusicVolume());
        assertEquals(0.0, s.getSfxVolume());
    }

    @Test
    void corruptStoredValuesFallBackToDefaults() {
        InMemorySettingsStore store = new InMemorySettingsStore();
        store.put("masterVolume", "loud");
        store.put("graphicsQuality", "ULTRA");
        GameSettings s = new GameSettings(store);
        assertEquals(0.8, s.getMasterVolume());
        assertEquals(GraphicsQuality.MEDIUM, s.getGraphicsQuality());
    }

    @Test
    void resetRestoresDefaults() {
        GameSettings s = new GameSettings(new InMemorySettingsStore());
        s.setMasterVolume(0.1);
        s.setShowFps(true);
        s.resetToDefaults();
        assertEquals(0.8, s.getMasterVolume());
        assertFalse(s.isShowFps());
    }
}
