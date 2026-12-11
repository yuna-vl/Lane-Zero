package com.lanezero.logic;

import com.lanezero.model.CarState;
import com.lanezero.model.GameMode;
import com.lanezero.model.InputCommand;

/**
 * Simulation driving mode that models fuel consumption, tyre wear, and grip loss.
 */
public class SimulationMode implements GameMode {

    public static final double INITIAL_FUEL = 100.0;
    public static final double FUEL_RATE = 5.0;
    public static final double WEAR_RATE = 0.002;
    public static final double MAX_WEAR = 1.0;
    public static final double FULL_GRIP = 1.0;
    public static final double MIN_GRIP = 0.4;

    private double fuel;
    private double wear;
    private double grip;

    /**
     * Creates a simulation mode starting with full fuel, zero tyre wear, and full grip.
     */
    public SimulationMode() {
        this.fuel = INITIAL_FUEL;
        this.wear = 0.0;
        this.grip = FULL_GRIP;
    }

    @Override
    public String getName() {
        return "Simulation";
    }

    @Override
    public CarState applyRules(CarState currentState, InputCommand command, double deltaTime) {
        if (currentState == null || command == null) {
            throw new IllegalArgumentException("State and command must not be null");
        }

        if (deltaTime > 0.0) {
            double throttle = Math.max(0.0, command.throttle());
            fuel = Math.max(0.0, fuel - FUEL_RATE * throttle * deltaTime);

            double speedMagnitude = Math.abs(currentState.speed());
            wear = Math.min(MAX_WEAR, wear + WEAR_RATE * speedMagnitude * deltaTime);

            grip = FULL_GRIP - wear * (FULL_GRIP - MIN_GRIP);
        }

        double adjustedSpeed = fuel <= 0.0 ? 0.0 : currentState.speed() * grip;
        return new CarState(
                currentState.x(),
                currentState.y(),
                currentState.z(),
                currentState.heading(),
                adjustedSpeed,
                currentState.drifting());
    }

    public double getFuel() {
        return fuel;
    }

    public double getWear() {
        return wear;
    }

    public double getGrip() {
        return grip;
    }
}
