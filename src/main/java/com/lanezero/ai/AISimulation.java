package com.lanezero.ai;

import com.lanezero.ai.AIModels.AICarState;
import com.lanezero.ai.AIModels.AICommand;
import com.lanezero.ai.AIModels.Waypoint;

import java.util.ArrayList;
import java.util.List;

/**
 * Tiny 2D car physics simulation used to test and demonstrate AIController without JavaFX.
 */
public class AISimulation {

    private static final double ACCELERATION = 24.0;
    private static final double NITRO_BONUS = 10.0;
    private static final double BRAKE_DECELERATION = 34.0;
    private static final double REVERSE_ACCELERATION = 10.0;
    private static final double MAX_REVERSE_SPEED = -8.0;
    private static final double DRAG = 0.25;
    private static final double TURN_RATE = 2.6;

    private final AIController controller;
    private AICarState carState;
    private double elapsedTime;

    public AISimulation(AIController controller, AICarState initialState) {
        this.controller = controller;
        this.carState = initialState;
    }

    /**
     * Advances the car by deltaTime seconds using the latest AIController command.
     */
    public AICommand step(double deltaTime) {
        AICommand cmd = controller.update(carState, deltaTime);

        double speed = carState.speed();
        double heading = carState.heading();

        if (cmd.throttle() > 0.0) {
            double boost = cmd.nitro() ? NITRO_BONUS : 0.0;
            speed += cmd.throttle() * (ACCELERATION + boost) * deltaTime;
        }
        if (cmd.brake() > 0.0) {
            if (speed > 0.5) {
                speed = Math.max(0.0, speed - cmd.brake() * BRAKE_DECELERATION * deltaTime);
            } else {
                speed = Math.max(MAX_REVERSE_SPEED, speed - cmd.brake() * REVERSE_ACCELERATION * deltaTime);
            }
        }

        // Apply gentle rolling drag.
        speed -= speed * DRAG * deltaTime;

        // Turn faster when moving forward, and invert turn sign when reversing.
        double direction = speed >= 0.0 ? 1.0 : -1.0;
        double speedFactor = Math.min(1.0, Math.abs(speed) / 8.0);
        heading += cmd.steer() * TURN_RATE * direction * speedFactor * deltaTime;

        double nextX = carState.x() + Math.cos(heading) * speed * deltaTime;
        double nextY = carState.y() + Math.sin(heading) * speed * deltaTime;

        carState = new AICarState(nextX, nextY, heading, speed);
        elapsedTime += deltaTime;
        return cmd;
    }

    /**
     * Runs the simulation until one full lap completes or maxSteps is reached.
     */
    public boolean runOneLap(double deltaTime, int maxSteps) {
        for (int i = 0; i < maxSteps; i++) {
            step(deltaTime);
            if (controller.getLapsCompleted() >= 1) {
                return true;
            }
        }
        return false;
    }

    /**
     * Builds a smooth counter-clockwise oval track of 16 waypoints.
     */
    public static List<Waypoint> createOvalTrack() {
        List<Waypoint> track = new ArrayList<>();
        int points = 16;
        double radiusX = 80.0;
        double radiusY = 45.0;
        for (int i = 0; i < points; i++) {
            double angle = (2.0 * Math.PI * i) / points;
            track.add(new Waypoint(radiusX * Math.cos(angle), radiusY * Math.sin(angle)));
        }
        return track;
    }

    public AICarState getCarState() {
        return carState;
    }

    public double getElapsedTime() {
        return elapsedTime;
    }

    public void setCarState(AICarState carState) {
        this.carState = carState;
    }
}
