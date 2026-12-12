package com.lanezero.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.layout.HBox;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

/**
 * Five-light race start gantry that illuminates red one by one, then turns green and triggers a callback.
 */
public class StartLights extends HBox {

    private static final int LIGHT_COUNT = 5;

    private final List<Circle> lights = new ArrayList<>();
    private Timeline timeline;

    public StartLights() {
        super(14);
        setAlignment(Pos.CENTER);
        getStyleClass().add("hud-panel");
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);

        for (int i = 0; i < LIGHT_COUNT; i++) {
            Circle light = new Circle(16);
            light.getStyleClass().add("start-light-off");
            lights.add(light);
            getChildren().add(light);
        }
    }

    /**
     * Runs the 5-light countdown sequence and invokes onRaceStart when lights turn green.
     */
    public void startSequence(Runnable onRaceStart) {
        stop();
        setVisible(true);
        setAllStyle("start-light-off");

        timeline = new Timeline();
        for (int i = 0; i < LIGHT_COUNT; i++) {
            int lightIndex = i;
            timeline.getKeyFrames().add(new KeyFrame(
                    Duration.seconds(0.6 * (i + 1)),
                    event -> setLightStyle(lights.get(lightIndex), "start-light-red")
            ));
        }

        timeline.getKeyFrames().add(new KeyFrame(
                Duration.seconds(0.6 * LIGHT_COUNT + 0.7),
                event -> {
                    setAllStyle("start-light-green");
                    if (onRaceStart != null) {
                        onRaceStart.run();
                    }
                }
        ));

        timeline.getKeyFrames().add(new KeyFrame(
                Duration.seconds(0.6 * LIGHT_COUNT + 1.9),
                event -> setVisible(false)
        ));

        timeline.playFromStart();
    }

    public void stop() {
        if (timeline != null) {
            timeline.stop();
        }
    }

    private void setAllStyle(String styleClass) {
        for (Circle light : lights) {
            setLightStyle(light, styleClass);
        }
    }

    private void setLightStyle(Circle light, String styleClass) {
        light.getStyleClass().removeAll("start-light-off", "start-light-red", "start-light-green");
        light.getStyleClass().add(styleClass);
    }
}
