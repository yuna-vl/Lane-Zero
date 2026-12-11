package com.lanezero.logic;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Plain value class for race and audio settings backed by a {@code .properties} file.
 */
public class RaceSettings {

    public static final int DEFAULT_LAPS = 3;
    public static final int DEFAULT_AI_DIFFICULTY = 2;
    public static final double DEFAULT_MASTER_VOLUME = 0.8;

    public static final int MIN_LAPS = 1;
    public static final int MIN_AI_DIFFICULTY = 1;
    public static final int MAX_AI_DIFFICULTY = 3;
    public static final double MIN_MASTER_VOLUME = 0.0;
    public static final double MAX_MASTER_VOLUME = 1.0;

    public static final String KEY_LAPS = "race.laps";
    public static final String KEY_AI_DIFFICULTY = "race.aiDifficulty";
    public static final String KEY_MASTER_VOLUME = "audio.masterVolume";

    private final int laps;
    private final int aiDifficulty;
    private final double masterVolume;

    /**
     * Creates a settings instance, clamping values into valid ranges.
     */
    public RaceSettings(int laps, int aiDifficulty, double masterVolume) {
        this.laps = Math.max(MIN_LAPS, laps);
        this.aiDifficulty = clampInt(aiDifficulty, MIN_AI_DIFFICULTY, MAX_AI_DIFFICULTY);
        this.masterVolume = Double.isFinite(masterVolume)
                ? clampDouble(masterVolume, MIN_MASTER_VOLUME, MAX_MASTER_VOLUME)
                : DEFAULT_MASTER_VOLUME;
    }

    /**
     * Loads settings from {@code file}, falling back to defaults when the file or
     * individual entries are missing or invalid, and clamping out-of-range numbers.
     */
    public static RaceSettings load(Path file) {
        if (file == null || !Files.exists(file)) {
            return new RaceSettings(DEFAULT_LAPS, DEFAULT_AI_DIFFICULTY, DEFAULT_MASTER_VOLUME);
        }

        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read race settings from " + file, e);
        }

        int laps = parseInt(props.getProperty(KEY_LAPS), DEFAULT_LAPS);
        int aiDifficulty = parseInt(props.getProperty(KEY_AI_DIFFICULTY), DEFAULT_AI_DIFFICULTY);
        double masterVolume = parseDouble(props.getProperty(KEY_MASTER_VOLUME), DEFAULT_MASTER_VOLUME);

        return new RaceSettings(laps, aiDifficulty, masterVolume);
    }

    /**
     * Writes all three settings to {@code file} with a short comment header.
     */
    public void save(Path file) {
        if (file == null) {
            throw new IllegalArgumentException("Settings file path must not be null");
        }

        Properties props = new Properties();
        props.setProperty(KEY_LAPS, Integer.toString(laps));
        props.setProperty(KEY_AI_DIFFICULTY, Integer.toString(aiDifficulty));
        props.setProperty(KEY_MASTER_VOLUME, Double.toString(masterVolume));

        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                props.store(out, "Lane Zero race settings");
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write race settings to " + file, e);
        }
    }

    public int getLaps() {
        return laps;
    }

    public int getAiDifficulty() {
        return aiDifficulty;
    }

    public double getMasterVolume() {
        return masterVolume;
    }

    private static int parseInt(String raw, int defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static double parseDouble(String raw, double defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            double parsed = Double.parseDouble(raw.trim());
            return Double.isFinite(parsed) ? parsed : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clampDouble(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
