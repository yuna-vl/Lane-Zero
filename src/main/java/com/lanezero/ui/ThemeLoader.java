package com.lanezero.ui;

import javafx.scene.Scene;
import javafx.scene.text.Font;

import java.io.InputStream;
import java.net.URL;

/**
 * Loads the bundled Barlow fonts and applies lanezero.css with a safe system-font fallback.
 */
public final class ThemeLoader {

    private static final String STYLESHEET_PATH = "/css/lanezero.css";
    private static final String[] FONT_PATHS = {
            "/fonts/Barlow-Regular.ttf",
            "/fonts/Barlow-Medium.ttf",
            "/fonts/Barlow-SemiBold.ttf",
            "/fonts/Barlow-Bold.ttf"
    };

    private static boolean fontsAttempted;
    private static boolean barlowLoaded;
    private static String activeFontFamily = "System";

    private ThemeLoader() {
    }

    /**
     * Attempts to load all bundled Barlow TTF fonts, falling back to the system font if missing.
     */
    public static synchronized String loadFonts() {
        if (fontsAttempted) {
            return activeFontFamily;
        }
        fontsAttempted = true;

        for (String fontPath : FONT_PATHS) {
            try (InputStream stream = ThemeLoader.class.getResourceAsStream(fontPath)) {
                if (stream == null) {
                    continue;
                }
                Font loaded = Font.loadFont(stream, 14);
                if (loaded != null && loaded.getFamily() != null && !loaded.getFamily().isBlank()) {
                    barlowLoaded = true;
                    activeFontFamily = loaded.getFamily();
                }
            } catch (Exception ignored) {
                // Keep trying remaining font files and fall back cleanly to system font if none load.
            }
        }
        return activeFontFamily;
    }

    /**
     * Loads fonts and attaches lanezero.css to the given JavaFX Scene.
     */
    public static void applyTheme(Scene scene) {
        if (scene == null) {
            return;
        }

        String family = loadFonts();
        URL cssUrl = ThemeLoader.class.getResource(STYLESHEET_PATH);
        if (cssUrl != null) {
            String externalForm = cssUrl.toExternalForm();
            if (!scene.getStylesheets().contains(externalForm)) {
                scene.getStylesheets().add(externalForm);
            }
        }

        if (!barlowLoaded && scene.getRoot() != null) {
            scene.getRoot().setStyle("-fx-font-family: '" + family + "';");
        }
    }

    public static boolean isBarlowLoaded() {
        return barlowLoaded;
    }

    public static String getActiveFontFamily() {
        return activeFontFamily;
    }
}
