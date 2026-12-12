package com.lanezero.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Rectangle;

import java.util.ArrayList;
import java.util.List;

/**
 * Transparent race HUD overlay displaying telemetry, track mini-map, rev strip, and nitro bar.
 */
public class RaceHud extends BorderPane {

    private static final double MAX_SPEED_KMH = 260.0;
    private static final int REV_SEGMENTS = 12;
    private static final double NITRO_BAR_WIDTH = 180.0;
    private static final double LAP_CYCLE_SECONDS = 14.0;

    private static final double[][] TRACK_POINTS = {
            {26, 86},
            {122, 86},
            {144, 68},
            {144, 30},
            {116, 16},
            {78, 16},
            {64, 42},
            {30, 42},
            {16, 62}
    };

    private final Label lapLabel = new Label("1/3");
    private final Label positionLabel = new Label("1/6");
    private final Label timeLabel = new Label("00:00.0");
    private final Label speedLabel = new Label("0");
    private final List<Rectangle> revBars = new ArrayList<>();
    private final Region nitroFill = new Region();
    private final Circle playerDot = new Circle(5);

    public RaceHud() {
        setPickOnBounds(false);
        setPadding(new Insets(20));

        setTop(buildTopRow());
        setBottom(buildBottomRow());
        update(new RaceSnapshot(0.0, 1, 3, 1, 6, 0.0, 1.0));
    }

    /**
     * Updates all HUD widgets from the latest RaceSnapshot.
     */
    public void update(RaceSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }

        double speed = Math.max(0.0, snapshot.speed());
        double nitro = Math.max(0.0, Math.min(1.0, snapshot.nitro()));

        lapLabel.setText(snapshot.lap() + "/" + snapshot.totalLaps());
        positionLabel.setText(snapshot.position() + "/" + snapshot.totalCars());
        timeLabel.setText(formatTime(snapshot.timeSeconds()));
        speedLabel.setText(String.valueOf(Math.round(speed)));

        updateRevStrip(speed);
        nitroFill.setPrefWidth(NITRO_BAR_WIDTH * nitro);

        double progress = (snapshot.timeSeconds() % LAP_CYCLE_SECONDS) / LAP_CYCLE_SECONDS;
        updatePlayerDot(progress);
    }

    private HBox buildTopRow() {
        VBox lapBox = createStatBlock("LAP", lapLabel);
        VBox posBox = createStatBlock("POS", positionLabel);
        VBox timeBox = createStatBlock("TIME", timeLabel);

        HBox statsPanel = new HBox(24, lapBox, posBox, timeBox);
        statsPanel.getStyleClass().add("hud-panel");
        statsPanel.setAlignment(Pos.CENTER_LEFT);

        Pane miniMap = buildMiniMap();
        VBox mapPanel = new VBox(6, createCaption("TRACK"), miniMap);
        mapPanel.getStyleClass().add("hud-panel");

        Region spacer = new Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);

        HBox topRow = new HBox(16, statsPanel, spacer, mapPanel);
        topRow.setPickOnBounds(false);
        return topRow;
    }

    private HBox buildBottomRow() {
        speedLabel.getStyleClass().add("hud-speed");
        Label unitLabel = new Label("KM/H");
        unitLabel.getStyleClass().add("hud-unit");

        HBox speedRow = new HBox(8, speedLabel, unitLabel);
        speedRow.setAlignment(Pos.BASELINE_RIGHT);

        HBox revStrip = buildRevStrip();
        StackPane nitroTrack = buildNitroBar();

        VBox telemetryPanel = new VBox(8, speedRow, revStrip, createCaption("NITRO"), nitroTrack);
        telemetryPanel.getStyleClass().add("hud-panel");
        telemetryPanel.setAlignment(Pos.CENTER_RIGHT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);

        HBox bottomRow = new HBox(spacer, telemetryPanel);
        bottomRow.setPickOnBounds(false);
        return bottomRow;
    }

    private VBox createStatBlock(String caption, Label valueLabel) {
        valueLabel.getStyleClass().add("hud-value");
        return new VBox(2, createCaption(caption), valueLabel);
    }

    private Label createCaption(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("hud-caption");
        return label;
    }

    private HBox buildRevStrip() {
        HBox strip = new HBox(4);
        strip.setAlignment(Pos.CENTER_RIGHT);
        for (int i = 0; i < REV_SEGMENTS; i++) {
            Rectangle bar = new Rectangle(11, 14);
            bar.setArcWidth(3);
            bar.setArcHeight(3);
            bar.getStyleClass().add("hud-rev-off");
            revBars.add(bar);
            strip.getChildren().add(bar);
        }
        return strip;
    }

    private StackPane buildNitroBar() {
        nitroFill.getStyleClass().add("hud-nitro-fill");
        nitroFill.setMinHeight(12);
        nitroFill.setPrefHeight(12);
        nitroFill.setMaxHeight(12);
        nitroFill.setPrefWidth(NITRO_BAR_WIDTH);
        nitroFill.setMaxWidth(Region.USE_PREF_SIZE);

        StackPane track = new StackPane(nitroFill);
        track.getStyleClass().add("hud-nitro-track");
        track.setPrefSize(NITRO_BAR_WIDTH + 4, 16);
        track.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        track.setPadding(new Insets(2));
        StackPane.setAlignment(nitroFill, Pos.CENTER_LEFT);
        return track;
    }

    private Pane buildMiniMap() {
        Path trackPath = new Path();
        trackPath.getStyleClass().add("hud-track-outline");
        trackPath.getElements().add(new MoveTo(TRACK_POINTS[0][0], TRACK_POINTS[0][1]));
        for (int i = 1; i < TRACK_POINTS.length; i++) {
            trackPath.getElements().add(new LineTo(TRACK_POINTS[i][0], TRACK_POINTS[i][1]));
        }
        trackPath.getElements().add(new ClosePath());

        playerDot.getStyleClass().add("hud-player-dot");
        playerDot.setCenterX(TRACK_POINTS[0][0]);
        playerDot.setCenterY(TRACK_POINTS[0][1]);

        Pane mapPane = new Pane(trackPath, playerDot);
        mapPane.setPrefSize(160, 102);
        mapPane.setMinSize(160, 102);
        mapPane.setMaxSize(160, 102);
        return mapPane;
    }

    private void updateRevStrip(double speed) {
        double ratio = Math.max(0.0, Math.min(1.0, speed / MAX_SPEED_KMH));
        int litCount = (int) Math.round(ratio * REV_SEGMENTS);

        for (int i = 0; i < revBars.size(); i++) {
            Rectangle bar = revBars.get(i);
            bar.getStyleClass().removeAll("hud-rev-off", "hud-rev-low", "hud-rev-mid", "hud-rev-high");
            if (i >= litCount) {
                bar.getStyleClass().add("hud-rev-off");
            } else if (i < 6) {
                bar.getStyleClass().add("hud-rev-low");
            } else if (i < 10) {
                bar.getStyleClass().add("hud-rev-mid");
            } else {
                bar.getStyleClass().add("hud-rev-high");
            }
        }
    }

    private void updatePlayerDot(double progress) {
        double normalized = progress - Math.floor(progress);
        int segmentCount = TRACK_POINTS.length;
        double scaled = normalized * segmentCount;
        int index = (int) Math.floor(scaled) % segmentCount;
        int nextIndex = (index + 1) % segmentCount;
        double t = scaled - Math.floor(scaled);

        double x = TRACK_POINTS[index][0] + (TRACK_POINTS[nextIndex][0] - TRACK_POINTS[index][0]) * t;
        double y = TRACK_POINTS[index][1] + (TRACK_POINTS[nextIndex][1] - TRACK_POINTS[index][1]) * t;
        playerDot.setCenterX(x);
        playerDot.setCenterY(y);
    }

    private String formatTime(double timeSeconds) {
        double safeSeconds = Math.max(0.0, timeSeconds);
        int totalTenths = (int) Math.floor(safeSeconds * 10.0);
        int minutes = totalTenths / 600;
        int seconds = (totalTenths / 10) % 60;
        int tenths = totalTenths % 10;
        return String.format("%02d:%02d.%d", minutes, seconds, tenths);
    }
}
