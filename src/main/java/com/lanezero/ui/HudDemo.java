package com.lanezero.ui;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * Standalone JavaFX demo showing RaceHud, FakeSnapshotGenerator, and StartLights over a dark background.
 */
public class HudDemo extends Application {

    private boolean raceStarted;
    private long lastTickNanos;
    private AnimationTimer timer;
    private StartLights startLights;

    @Override
    public void start(Stage stage) {
        FakeSnapshotGenerator generator = new FakeSnapshotGenerator();
        RaceHud raceHud = new RaceHud();
        raceHud.update(generator.initialSnapshot());

        startLights = new StartLights();
        Label backgroundLabel = new Label("LANE ZERO  //  HUD DEMO");
        backgroundLabel.getStyleClass().add("dim-label");

        StackPane root = new StackPane(backgroundLabel, raceHud, startLights);
        StackPane.setAlignment(startLights, Pos.TOP_CENTER);
        startLights.setTranslateY(90);

        Scene scene = new Scene(root, 1280, 720);
        ThemeLoader.applyTheme(scene);

        stage.setTitle("Lane Zero - HUD Demo");
        stage.setScene(scene);
        stage.show();

        startLights.startSequence(() -> raceStarted = true);

        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (!raceStarted) {
                    lastTickNanos = now;
                    return;
                }
                if (lastTickNanos == 0) {
                    lastTickNanos = now;
                    return;
                }
                double deltaSeconds = (now - lastTickNanos) / 1_000_000_000.0;
                lastTickNanos = now;
                raceHud.update(generator.nextSnapshot(deltaSeconds));
            }
        };
        timer.start();
    }

    @Override
    public void stop() {
        if (timer != null) {
            timer.stop();
        }
        if (startLights != null) {
            startLights.stop();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
