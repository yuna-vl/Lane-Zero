package com.lanezero.model;

/**
 * Unified driving input command shared by player controls and AI opponents.
 * <p>DRAFT: team to confirm in week 3.</p>
 *
 * @param throttle throttle amount in [0.0, 1.0]
 * @param brake    brake amount in [0.0, 1.0]
 * @param steer    steering input in [-1.0, 1.0] (negative = left, positive = right)
 * @param nitro    whether nitro boost is active
 */
public record InputCommand(
        double throttle,
        double brake,
        double steer,
        boolean nitro
) {
}
