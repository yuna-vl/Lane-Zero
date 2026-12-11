package com.lanezero.logic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RaceSettingsTest {

    @TempDir
    Path tempDir;

    @Test
    void missingFileLoadsDefaults() {
        Path missing = tempDir.resolve("missing.properties");

        RaceSettings settings = RaceSettings.load(missing);

        assertEquals(RaceSettings.DEFAULT_LAPS, settings.getLaps());
        assertEquals(RaceSettings.DEFAULT_AI_DIFFICULTY, settings.getAiDifficulty());
        assertEquals(RaceSettings.DEFAULT_MASTER_VOLUME, settings.getMasterVolume(), 0.0001);
    }

    @Test
    void savingThenLoadingReturnsSameValues() throws IOException {
        Path file = tempDir.resolve("settings.properties");
        RaceSettings saved = new RaceSettings(5, 3, 0.45);

        saved.save(file);
        RaceSettings loaded = RaceSettings.load(file);

        assertEquals(5, loaded.getLaps());
        assertEquals(3, loaded.getAiDifficulty());
        assertEquals(0.45, loaded.getMasterVolume(), 0.0001);

        String content = Files.readString(file);
        assertTrue(content.contains(RaceSettings.KEY_LAPS));
        assertTrue(content.contains(RaceSettings.KEY_AI_DIFFICULTY));
        assertTrue(content.contains(RaceSettings.KEY_MASTER_VOLUME));
    }

    @Test
    void outOfRangeValuesAreClamped() throws IOException {
        Path file = tempDir.resolve("clamped.properties");
        Files.writeString(file, """
                race.laps=0
                race.aiDifficulty=9
                audio.masterVolume=2.0
                """);

        RaceSettings loadedHigh = RaceSettings.load(file);
        assertEquals(1, loadedHigh.getLaps());
        assertEquals(3, loadedHigh.getAiDifficulty());
        assertEquals(1.0, loadedHigh.getMasterVolume(), 0.0001);

        Files.writeString(file, """
                race.laps=-4
                race.aiDifficulty=0
                audio.masterVolume=-0.5
                """);

        RaceSettings loadedLow = RaceSettings.load(file);
        assertEquals(1, loadedLow.getLaps());
        assertEquals(1, loadedLow.getAiDifficulty());
        assertEquals(0.0, loadedLow.getMasterVolume(), 0.0001);
    }

    @Test
    void nonNumericValuesFallBackToDefaults() throws IOException {
        Path file = tempDir.resolve("invalid.properties");
        Files.writeString(file, """
                race.laps=abc
                race.aiDifficulty=hard
                audio.masterVolume=loud
                """);

        RaceSettings loaded = RaceSettings.load(file);

        assertEquals(RaceSettings.DEFAULT_LAPS, loaded.getLaps());
        assertEquals(RaceSettings.DEFAULT_AI_DIFFICULTY, loaded.getAiDifficulty());
        assertEquals(RaceSettings.DEFAULT_MASTER_VOLUME, loaded.getMasterVolume(), 0.0001);
    }
}
