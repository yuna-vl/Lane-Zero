package com.lanezero.ai;

/**
 * AI difficulty levels controlling top speed, steering precision, and mistake frequency.
 */
public enum Difficulty {
    EASY(24.0, 0.72, 0.16, 0.25, false),
    MEDIUM(34.0, 0.88, 0.06, 0.12, true),
    HARD(44.0, 0.98, 0.01, 0.03, true);

    private final double maxSpeed;
    private final double steeringAccuracy;
    private final double mistakeChance;
    private final double mistakeAmplitude;
    private final boolean nitroAllowed;

    Difficulty(double maxSpeed, double steeringAccuracy, double mistakeChance,
               double mistakeAmplitude, boolean nitroAllowed) {
        this.maxSpeed = maxSpeed;
        this.steeringAccuracy = steeringAccuracy;
        this.mistakeChance = mistakeChance;
        this.mistakeAmplitude = mistakeAmplitude;
        this.nitroAllowed = nitroAllowed;
    }

    public double getMaxSpeed() {
        return maxSpeed;
    }

    public double getSteeringAccuracy() {
        return steeringAccuracy;
    }

    public double getMistakeChance() {
        return mistakeChance;
    }

    public double getMistakeAmplitude() {
        return mistakeAmplitude;
    }

    public boolean isNitroAllowed() {
        return nitroAllowed;
    }
}
