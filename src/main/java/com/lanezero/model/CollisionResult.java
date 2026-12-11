package com.lanezero.model;

/**
 * Outcome of a collision check between two {@link Collidable} objects.
 * <p>DRAFT: team to confirm in week 3.</p>
 *
 * @param collided        {@code true} if a collision occurred
 * @param bounceX         bounce impulse along the X axis
 * @param bounceZ         bounce impulse along the Z axis
 * @param speedLossFactor fraction of speed lost on impact in [0.0, 1.0]
 */
public record CollisionResult(
        boolean collided,
        double bounceX,
        double bounceZ,
        double speedLossFactor
) {
}
