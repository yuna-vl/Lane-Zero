package com.lanezero.car.service;

import java.util.Locale;

/**
 * PERSON 2. Player-adjustable settings shown on the Settings screen. Other members read them through
 * a shared {@link GameSettings} instance (e.g. Person 1: graphics quality / show FPS; Person 3/4: sound
 * volumes). Values are validated and persisted through a {@link SettingsStore}.
 */
public class GameSettings {

    /** Graphics presets; the 3D scene (Person 1) decides what each one means. */
    public enum GraphicsQuality { LOW, MEDIUM, HIGH }

    private static final String K_MASTER = "masterVolume";
    private static final String K_SFX = "sfxVolume";
    private static final String K_MUSIC = "musicVolume";
    private static final String K_QUALITY = "graphicsQuality";
    private static final String K_FPS = "showFps";
    private static final String K_FULLSCREEN = "fullscreen";

    private final SettingsStore store;

    private double masterVolume;
    private double sfxVolume;
    private double musicVolume;
    private GraphicsQuality graphicsQuality;
    private boolean showFps;
    private boolean fullscreen;

    public GameSettings(SettingsStore store) {
        this.store = store;
        load();
    }

    public final void load() {
        masterVolume = parseVolume(store.get(K_MASTER, null), 0.8);
        sfxVolume = parseVolume(store.get(K_SFX, null), 0.8);
        musicVolume = parseVolume(store.get(K_MUSIC, null), 0.5);
        graphicsQuality = parseQuality(store.get(K_QUALITY, null));
        showFps = Boolean.parseBoolean(store.get(K_FPS, "false"));
        fullscreen = Boolean.parseBoolean(store.get(K_FULLSCREEN, "false"));
    }

    public void save() {
        store.put(K_MASTER, Double.toString(masterVolume));
        store.put(K_SFX, Double.toString(sfxVolume));
        store.put(K_MUSIC, Double.toString(musicVolume));
        store.put(K_QUALITY, graphicsQuality.name());
        store.put(K_FPS, Boolean.toString(showFps));
        store.put(K_FULLSCREEN, Boolean.toString(fullscreen));
    }

    public void resetToDefaults() {
        masterVolume = 0.8;
        sfxVolume = 0.8;
        musicVolume = 0.5;
        graphicsQuality = GraphicsQuality.MEDIUM;
        showFps = false;
        fullscreen = false;
    }

    public double getMasterVolume() { return masterVolume; }
    public void setMasterVolume(double v) { masterVolume = clamp(v); }

    public double getSfxVolume() { return sfxVolume; }
    public void setSfxVolume(double v) { sfxVolume = clamp(v); }

    public double getMusicVolume() { return musicVolume; }
    public void setMusicVolume(double v) { musicVolume = clamp(v); }

    public GraphicsQuality getGraphicsQuality() { return graphicsQuality; }
    public void setGraphicsQuality(GraphicsQuality q) { graphicsQuality = q == null ? GraphicsQuality.MEDIUM : q; }

    public boolean isShowFps() { return showFps; }
    public void setShowFps(boolean v) { showFps = v; }

    public boolean isFullscreen() { return fullscreen; }
    public void setFullscreen(boolean v) { fullscreen = v; }

    private static double clamp(double v) {
        return Double.isNaN(v) ? 0 : Math.max(0.0, Math.min(1.0, v));
    }

    private static double parseVolume(String s, double fallback) {
        if (s == null) {
            return fallback;
        }
        try {
            return clamp(Double.parseDouble(s));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static GraphicsQuality parseQuality(String s) {
        if (s == null) {
            return GraphicsQuality.MEDIUM;
        }
        try {
            return GraphicsQuality.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return GraphicsQuality.MEDIUM;
        }
    }
}
