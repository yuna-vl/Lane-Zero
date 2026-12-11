package com.lanezero.model;

/**
 * Immutable snapshot of a car's position and motion in world space.
 * <p>DRAFT: team to confirm in week 3.</p>
 *
 * @param x        world X coordinate
 * @param y        world Y (elevation) coordinate
 * @param z        world Z coordinate
 * @param heading  yaw angle in degrees
 * @param speed    forward speed
 * @param drifting whether the car is currently drifting
 */
public record CarState(
        double x,
        double y,
        double z,
        double heading,
        double speed,
        boolean drifting
) {
}
