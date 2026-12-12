package com.lanezero.ui;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

/**
 * Animated desktop racing background with a dark-blue gradient, horizon glow,
 * perspective track, and drifting diagonal yellow speed streaks.
 */
public class RacingBackground extends Pane {

    private static final Color SKY_TOP = Color.web("#070B14");
    private static final Color SKY_HORIZON = Color.web("#0E1526");
    private static final Color GROUND_BOTTOM = Color.web("#0E0F12");
    private static final Color ACCENT_YELLOW = Color.web("#FFC400");

    private final Rectangle backdrop = new Rectangle();
    private final Ellipse horizonGlow = new Ellipse();
    private final Polygon roadSurface = new Polygon();
    private final Line horizonLine = new Line();
    private final Line leftEdge = new Line();
    private final Line rightEdge = new Line();
    private final Line leftInnerLane = new Line();
    private final Line rightInnerLane = new Line();
    private final List<Rectangle> centerDashes = new ArrayList<>();
    private final List<Rectangle> speedStreaks = new ArrayList<>();
    private final List<TranslateTransition> streakAnimations = new ArrayList<>();
    private final Rectangle clipRect = new Rectangle();

    private Timeline roadDashTimeline;
    private double dashPhase;

    public RacingBackground() {
        setPickOnBounds(false);
        setMouseTransparent(true);

        clipRect.widthProperty().bind(widthProperty());
        clipRect.heightProperty().bind(heightProperty());
        setClip(clipRect);

        backdrop.widthProperty().bind(widthProperty());
        backdrop.heightProperty().bind(heightProperty());
        backdrop.setFill(new LinearGradient(
                0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, SKY_TOP),
                new Stop(0.45, SKY_HORIZON),
                new Stop(1.0, GROUND_BOTTOM)
        ));

        horizonGlow.setFill(new RadialGradient(
                0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.rgb(255, 196, 0, 0.22)),
                new Stop(0.45, Color.rgb(255, 196, 0, 0.07)),
                new Stop(1.0, Color.TRANSPARENT)
        ));

        roadSurface.setFill(new LinearGradient(
                0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.rgb(16, 20, 30, 0.90)),
                new Stop(1.0, Color.rgb(14, 15, 18, 0.96))
        ));

        horizonLine.setStroke(Color.rgb(255, 196, 0, 0.25));
        horizonLine.setStrokeWidth(1.2);

        leftEdge.setStroke(Color.rgb(255, 196, 0, 0.38));
        leftEdge.setStrokeWidth(2.0);
        rightEdge.setStroke(Color.rgb(255, 196, 0, 0.38));
        rightEdge.setStrokeWidth(2.0);

        leftInnerLane.setStroke(Color.rgb(154, 160, 166, 0.14));
        leftInnerLane.setStrokeWidth(1.2);
        rightInnerLane.setStroke(Color.rgb(154, 160, 166, 0.14));
        rightInnerLane.setStrokeWidth(1.2);

        getChildren().addAll(
                backdrop,
                horizonGlow,
                roadSurface,
                horizonLine,
                leftInnerLane,
                rightInnerLane,
                leftEdge,
                rightEdge
        );

        createCenterDashes();
        createSpeedStreaks();

        widthProperty().addListener((obs, oldVal, newVal) -> updateLayout());
        heightProperty().addListener((obs, oldVal, newVal) -> updateLayout());

        startAnimations();
    }

    private void createCenterDashes() {
        for (int i = 0; i < 6; i++) {
            Rectangle dash = new Rectangle();
            dash.setFill(Color.rgb(255, 196, 0, 0.42));
            dash.setArcWidth(2);
            dash.setArcHeight(2);
            centerDashes.add(dash);
            getChildren().add(dash);
        }
    }

    private void createSpeedStreaks() {
        double[] widths = {240, 180, 300, 150, 260, 210, 170};
        double[] heights = {2.5, 2.0, 3.0, 1.5, 2.5, 2.0, 1.8};
        double[] opacities = {0.14, 0.10, 0.16, 0.08, 0.12, 0.09, 0.13};
        double[] durations = {6.5, 5.2, 7.8, 4.8, 6.0, 7.0, 5.6};

        for (int i = 0; i < widths.length; i++) {
            Rectangle streak = new Rectangle(widths[i], heights[i], ACCENT_YELLOW);
            streak.setOpacity(opacities[i]);
            streak.setRotate(-20);
            streak.setArcWidth(3);
            streak.setArcHeight(3);
            speedStreaks.add(streak);
            getChildren().add(streak);

            // Smooth diagonal drift animation for each background speed streak.
            TranslateTransition transition = new TranslateTransition(Duration.seconds(durations[i]), streak);
            transition.setFromX(-220);
            transition.setByX(680);
            transition.setFromY(90);
            transition.setByY(-240);
            transition.setCycleCount(Animation.INDEFINITE);
            transition.setInterpolator(Interpolator.LINEAR);
            transition.jumpTo(Duration.seconds(i * 0.9));
            streakAnimations.add(transition);
        }
    }

    /**
     * Starts the lightweight road-dash and diagonal speed-streak animations.
     */
    private void startAnimations() {
        // Lightweight timeline advancing center road dashes toward the bottom of the screen.
        roadDashTimeline = new Timeline(new KeyFrame(Duration.millis(33), event -> {
            dashPhase = (dashPhase + 0.014) % 1.0;
            updateCenterDashes();
        }));
        roadDashTimeline.setCycleCount(Animation.INDEFINITE);
        roadDashTimeline.play();

        for (TranslateTransition transition : streakAnimations) {
            transition.play();
        }
    }

    private void updateLayout() {
        double w = getWidth();
        double h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        double horizonX = w * 0.50;
        double horizonY = h * 0.44;
        double roadTopHalf = w * 0.035;
        double roadBottomHalf = w * 0.44;

        horizonGlow.setCenterX(horizonX);
        horizonGlow.setCenterY(horizonY);
        horizonGlow.setRadiusX(w * 0.42);
        horizonGlow.setRadiusY(h * 0.19);

        horizonLine.setStartX(0);
        horizonLine.setStartY(horizonY);
        horizonLine.setEndX(w);
        horizonLine.setEndY(horizonY);

        roadSurface.getPoints().setAll(
                horizonX - roadTopHalf, horizonY,
                horizonX + roadTopHalf, horizonY,
                horizonX + roadBottomHalf, h,
                horizonX - roadBottomHalf, h
        );

        leftEdge.setStartX(horizonX - roadTopHalf);
        leftEdge.setStartY(horizonY);
        leftEdge.setEndX(horizonX - roadBottomHalf);
        leftEdge.setEndY(h);

        rightEdge.setStartX(horizonX + roadTopHalf);
        rightEdge.setStartY(horizonY);
        rightEdge.setEndX(horizonX + roadBottomHalf);
        rightEdge.setEndY(h);

        leftInnerLane.setStartX(horizonX - roadTopHalf * 0.35);
        leftInnerLane.setStartY(horizonY);
        leftInnerLane.setEndX(horizonX - roadBottomHalf * 0.38);
        leftInnerLane.setEndY(h);

        rightInnerLane.setStartX(horizonX + roadTopHalf * 0.35);
        rightInnerLane.setStartY(horizonY);
        rightInnerLane.setEndX(horizonX + roadBottomHalf * 0.38);
        rightInnerLane.setEndY(h);

        for (int i = 0; i < speedStreaks.size(); i++) {
            Rectangle streak = speedStreaks.get(i);
            streak.setLayoutX((w * 0.10) + ((i * 0.14) % 0.85) * w);
            streak.setLayoutY((h * 0.12) + ((i * 0.17) % 0.72) * h);
        }

        updateCenterDashes();
    }

    private void updateCenterDashes() {
        double w = getWidth();
        double h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        double horizonX = w * 0.50;
        double horizonY = h * 0.44;
        double roadHeight = h - horizonY;
        int count = centerDashes.size();

        for (int i = 0; i < count; i++) {
            double linear = ((i / (double) count) + dashPhase) % 1.0;
            // Square the progress so dashes accelerate and grow naturally with perspective.
            double depth = linear * linear;
            double dashWidth = 2.0 + 7.0 * depth;
            double dashHeight = 6.0 + 34.0 * depth;

            Rectangle dash = centerDashes.get(i);
            dash.setWidth(dashWidth);
            dash.setHeight(dashHeight);
            dash.setX(horizonX - dashWidth / 2.0);
            dash.setY(horizonY + depth * roadHeight);
            dash.setOpacity(0.12 + 0.45 * depth);
        }
    }
}
