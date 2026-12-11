package com.lanezero.logic;

/**
 * Pure numeric decision logic for skid marks, smoke intensity, and fake shadow offsets.
 */
public class EffectsManager {

    public static final double SKID_GRIP_THRESHOLD = 0.6;
    public static final double SKID_MIN_SPEED = 10.0;
    public static final double SMOKE_START_WEAR = 0.7;
    public static final double SHADOW_DISTANCE = 0.5;

    /**
     * Returns {@code true} if the car should spawn a skid mark on this frame.
     */
    public static boolean shouldSpawnSkidMark(double grip, double speed, boolean drifting) {
        if (drifting) {
            return true;
        }
        return grip < SKID_GRIP_THRESHOLD && Math.abs(speed) > SKID_MIN_SPEED;
    }

    /**
     * Returns smoke intensity in {@code [0.0, 1.0]} based on tyre wear.
     */
    public static double smokeIntensity(double wear) {
        if (wear <= SMOKE_START_WEAR) {
            return 0.0;
        }
        if (wear >= 1.0) {
            return 1.0;
        }
        return (wear - SMOKE_START_WEAR) / (1.0 - SMOKE_START_WEAR);
    }

    /**
     * Returns {@code {dx, dy}} for the fake shadow offset opposite to {@code heading} (in degrees).
     */
    public static double[] shadowOffset(double heading) {
        double radians = Math.toRadians(heading);
        double dx = -SHADOW_DISTANCE * Math.cos(radians);
        double dy = -SHADOW_DISTANCE * Math.sin(radians);
        return new double[] { dx, dy };
    }
}
