package com.lanezero.ui;

import javafx.css.CssParser;
import javafx.css.Stylesheet;
import org.junit.jupiter.api.Test;

import java.net.URL;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless-safe tests for UI resources, stylesheet parsing, theme loading, and fake HUD snapshots.
 */
class UiComponentsTest {

    @Test
    void fxmlAndStylesheetResourcesExistAndCssParses() throws Exception {
        assertNotNull(UiComponentsTest.class.getResource("/fxml/login.fxml"));
        assertNotNull(UiComponentsTest.class.getResource("/fxml/register.fxml"));
        assertNotNull(UiComponentsTest.class.getResource("/fxml/dashboard.fxml"));

        URL cssUrl = UiComponentsTest.class.getResource("/css/lanezero.css");
        assertNotNull(cssUrl);

        CssParser.errorsProperty().clear();
        Stylesheet stylesheet = new CssParser().parse(cssUrl);
        assertNotNull(stylesheet);
        assertTrue(CssParser.errorsProperty().isEmpty(),
                "Expected no CSS parse errors, found: " + CssParser.errorsProperty());
    }

    @Test
    void themeLoaderLoadsFontsOrFallsBackSafely() {
        String family = ThemeLoader.loadFonts();
        assertNotNull(family);
        assertTrue(!family.isBlank());
    }

    @Test
    void fakeSnapshotGeneratorProducesBoundedMovingTelemetry() {
        FakeSnapshotGenerator generator = new FakeSnapshotGenerator();
        RaceSnapshot start = generator.initialSnapshot();
        assertEquals(0.0, start.speed());
        assertEquals(1, start.lap());

        RaceSnapshot next = generator.nextSnapshot(1.5);
        assertTrue(next.speed() > 0.0);
        assertTrue(next.lap() >= 1 && next.lap() <= next.totalLaps());
        assertTrue(next.position() >= 1 && next.position() <= next.totalCars());
        assertTrue(next.timeSeconds() > 0.0);
        assertTrue(next.nitro() >= 0.0 && next.nitro() <= 1.0);
    }

    @Test
    void passwordStrengthEvaluatesWeakOkayAndStrong() {
        assertEquals(PasswordFieldSupport.Strength.NONE, PasswordFieldSupport.evaluateStrength(""));
        assertEquals(PasswordFieldSupport.Strength.WEAK, PasswordFieldSupport.evaluateStrength("abc12"));
        assertEquals(PasswordFieldSupport.Strength.WEAK, PasswordFieldSupport.evaluateStrength("alllowercase"));
        assertEquals(PasswordFieldSupport.Strength.OKAY, PasswordFieldSupport.evaluateStrength("Driver1"));
        assertEquals(PasswordFieldSupport.Strength.STRONG, PasswordFieldSupport.evaluateStrength("LaneZero#21"));
    }
}
