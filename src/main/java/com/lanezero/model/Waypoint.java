package com.lanezero.model;

/**
 * Track waypoint used for track building, checkpoints, and AI navigation.
 * <p>DRAFT: team to confirm in week 3.</p>
 *
 * @param x           world X coordinate
 * @param z           world Z coordinate
 * @param targetSpeed suggested target speed for AI around this point
 * @param width       track width at this waypoint
 */
public record Waypoint(
        double x,
        double z,
        double targetSpeed,
        double width
) {
}
