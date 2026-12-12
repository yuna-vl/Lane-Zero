package com.lanezero.car;

/**
 * PERSON 2. Immutable base (un-upgraded) handling figures of a car.
 *
 * @param maxSpeed      top speed in m/s
 * @param acceleration  full-throttle acceleration at standstill in m/s^2
 * @param brakeForce    braking deceleration in m/s^2
 * @param steeringRate  maximum yaw rate in rad/s (at low-to-medium speed)
 * @param grip          how fast the travel direction follows the heading, 1/s (higher = less drift)
 * @param mass          kilograms (used for collision push-back weighting by the arcade rules)
 */
public record CarStats(double maxSpeed, double acceleration, double brakeForce,
                       double steeringRate, double grip, double mass) {

    public CarStats {
        if (maxSpeed <= 0 || acceleration <= 0 || brakeForce <= 0
                || steeringRate <= 0 || grip <= 0 || mass <= 0) {
            throw new IllegalArgumentException("All car stats must be positive: " + this);
        }
    }
}
