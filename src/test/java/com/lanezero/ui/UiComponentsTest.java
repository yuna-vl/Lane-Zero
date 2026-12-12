package com.lanezero.ui;

import javafx.application.Platform;
import javafx.css.CssParser;
import javafx.css.Stylesheet;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.shape.SVGPath;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.net.URL;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for UI resources, stylesheet parsing, FXML loading, theme loading, password strength, and fake HUD snapshots.
 */
class UiComponentsTest {

    private static boolean initJavaFxToolkit() {
        try {
            Platform.startup(() -> Platform.setImplicitExit(false));
            return true;
        } catch (IllegalStateException alreadyStarted) {
            return true;
        } catch (Throwable headlessOrUnavailable) {
            return false;
        }
    }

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
    void allFxmlScreensLoadWithoutLoadException() throws Exception {
        Assumptions.assumeTrue(initJavaFxToolkit(), "Skipping FXML load test: JavaFX display unavailable");

        String[] screens = {
                ScreenManager.LOGIN_FXML,
                ScreenManager.REGISTER_FXML,
                ScreenManager.DASHBOARD_FXML
        };

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();

        Platform.runLater(() -> {
            try {
                for (String fxml : screens) {
                    FXMLLoader loader = new FXMLLoader(UiComponentsTest.class.getResource(fxml));
                    Parent root = loader.load();
                    assertNotNull(root, "Root should load for " + fxml);
                }
                SVGPath eyeOff = new SVGPath();
                eyeOff.setContent(PasswordFieldSupport.EYE_OFF_PATH);
                assertNotNull(eyeOff.getContent());
            } catch (Throwable t) {
                failure.set(t);
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(10, TimeUnit.SECONDS), "Timed out loading FXML screens");
        if (failure.get() != null) {
            throw new AssertionError("Failed to load FXML screens", failure.get());
        }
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
