package com.lanezero.car;

/**
 * PERSON 2 (Member 2). The single command format for player AND AI cars (work-division hand-offs:
 * Member 1 -> Member 2 "throttle, brake, steer, nitro"; Member 4 -> Member 2 "same format as player input").
 *
 * @param throttle 0..1 (clamped)
 * @param brake    0..1 (clamped); also reverses once stopped
 * @param steer    -1 (left) .. +1 (right) (clamped)
 * @param nitro    true while the nitro key is held
 */
public record DriveInput(double throttle, double brake, double steer, boolean nitro) {

    public static final DriveInput NONE = new DriveInput(0, 0, 0, false);

    public DriveInput {
        throttle = clamp(throttle, 0, 1);
        brake = clamp(brake, 0, 1);
        steer = clamp(steer, -1, 1);
    }

    private static double clamp(double v, double lo, double hi) {
        return Double.isNaN(v) ? 0 : Math.max(lo, Math.min(hi, v));
    }
}
