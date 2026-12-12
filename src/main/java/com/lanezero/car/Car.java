package com.lanezero.car;

import com.lanezero.model.*;

import java.util.EnumMap;
import java.util.Map;

/**
 * PERSON 2. Abstract base car: arcade physics for acceleration, braking, steering and grip,
 * plus upgrade handling and collision bookkeeping.
 *
 * <h3>Physics model</h3>
 * The car has a <em>heading</em> (where the nose points) and a <em>travel direction</em>
 * ({@code moveAngle}, where the car actually moves). Steering rotates the heading; grip pulls the
 * travel direction toward the heading. Low grip = the two diverge = a slide ("drift").
 * The angle between them is the <em>slip angle</em>; ArcadeMode turns slip into nitro and points.
 *
 * <h3>Per-frame usage</h3>
 * <pre>
 *   car.accelerate(dt) / car.brake(dt)      // from input or AIController (optional each frame)
 *   car.steer(direction, dt)                // direction in [-1, 1]
 *   car.update(dt)                          // always, exactly once per frame
 * </pre>
 */
public abstract class Car extends GameObject implements Drivable, Collidable, Upgradeable {

    /** Slip angle (rad) above which the car counts as drifting. */
    public static final double DRIFT_SLIP_THRESHOLD = 0.20;
    /** Fraction of top speed below which a slide is not a drift. */
    public static final double DRIFT_MIN_SPEED_FRACTION = 0.35;
    /** Reverse is limited to this fraction of top speed. */
    public static final double REVERSE_SPEED_FRACTION = 0.30;
    /** Collision circle radius in metres. */
    public static final double COLLISION_RADIUS = 1.4;
    /** Default fraction of speed lost on car-to-car collision when using {@link #checkCollision(Collidable)}. */
    public static final double DEFAULT_COLLISION_SPEED_LOSS = 0.35;
    /** Half extents of the car's body rectangle (for Member 3's bounding-box collisions). */
    public static final double HALF_LENGTH = 2.3;
    public static final double HALF_WIDTH = 0.95;

    /** Axis-aligned world bounds of the (rotated) car body on the XZ plane. */
    public record Bounds(double minX, double maxX, double minZ, double maxZ) {
        public boolean overlaps(Bounds o) {
            return minX < o.maxX && maxX > o.minX && minZ < o.maxZ && maxZ > o.minZ;
        }
    }

    private final String name;
    private final CarType type;
    private final CarStats baseStats;
    private final Map<UpgradeType, Integer> upgrades = new EnumMap<>(UpgradeType.class);

    private double speed;          // signed, along heading
    private double moveAngle;      // direction of travel
    private double slipAngle;      // |angle between heading-direction and travel direction|
    private double driftAmount;    // 0..1
    private double boostMultiplier = 1.0;
    private double surfaceGrip = 1.0;
    private double surfaceDrag = 1.0;
    private int collisionCount;
    private double lastImpactSpeed;

    protected Car(String name, CarType type, CarStats baseStats) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Car name required");
        }
        this.name = name;
        this.type = type;
        this.baseStats = baseStats;
        for (UpgradeType u : UpgradeType.values()) {
            upgrades.put(u, 0);
        }
    }

    // ------------------------------------------------------------------ identity / stats

    public String getName() {
        return name;
    }

    public CarType getType() {
        return type;
    }

    public CarStats getBaseStats() {
        return baseStats;
    }

    /** Effective top speed in m/s including upgrades and any active boost. */
    public double getMaxSpeed() {
        return baseStats.maxSpeed() * (1 + 0.04 * level(UpgradeType.ENGINE)) * boostMultiplier;
    }

    public double getAcceleration() {
        return baseStats.acceleration() * (1 + 0.06 * level(UpgradeType.ENGINE)) * boostMultiplier;
    }

    public double getBrakeForce() {
        return baseStats.brakeForce() * (1 + 0.08 * level(UpgradeType.BRAKES));
    }

    public double getSteeringRate() {
        return baseStats.steeringRate() * (1 + 0.03 * level(UpgradeType.TYRES));
    }

    /** Effective grip including upgrades and the surface multiplier set by the track. */
    public double getGrip() {
        return baseStats.grip() * (1 + 0.06 * level(UpgradeType.TYRES)) * surfaceGrip;
    }

    /** Relative nitro tank size; 1.0 stock, +0.1 per NITRO level. */
    public double getNitroCapacity() {
        return 1.0 + 0.10 * level(UpgradeType.NITRO);
    }

    public double getMass() {
        return baseStats.mass();
    }

    // ------------------------------------------------------------------ Drivable

    public void accelerate(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }
        if (speed < 0) {
            // still rolling backwards: throttle brakes the reverse motion first
            speed = Math.min(0, speed + getBrakeForce() * deltaSeconds);
            return;
        }
        double max = getMaxSpeed();
        double ratio = Math.min(1.0, speed / max);
        double taper = 1.0 - ratio * ratio;
        // throttle cancels the baseline rolling/air drag so the stated top speed is actually reachable
        // (off-road surfaceDrag is NOT cancelled, so grass still slows the car)
        speed = Math.min(max, speed + (getAcceleration() * taper + baseDrag(speed)) * deltaSeconds);
    }

    private static double baseDrag(double speed) {
        return 3.0 + 0.02 * Math.abs(speed);
    }

    /** Brakes while moving forward; once stopped it engages reverse (slowly). */
    public void brake(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }
        if (speed > 0) {
            speed = Math.max(0, speed - getBrakeForce() * deltaSeconds);
        } else {
            double reverseMax = -getMaxSpeed() * REVERSE_SPEED_FRACTION;
            speed = Math.max(reverseMax, speed - getAcceleration() * 0.5 * deltaSeconds);
        }
    }

    /** @param direction -1 = full left, +1 = full right (clamped). */
    public void steer(double direction, double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }
        double d = Math.max(-1.0, Math.min(1.0, direction));
        double absSpeed = Math.abs(speed);
        double lowSpeed = Math.min(1.0, absSpeed / 5.0);                       // no pivoting on the spot
        double highSpeed = 1.0 - 0.4 * Math.min(1.0, absSpeed / getMaxSpeed()); // heavier at speed
        double reverse = speed < 0 ? -1.0 : 1.0;
        setHeading(getHeading() + d * getSteeringRate() * lowSpeed * highSpeed * reverse * deltaSeconds);
    }

    public double getSpeed() {
        return speed;
    }

    /**
     * Applies one frame of unified {@link InputCommand} controls and advances physics once.
     * Nitro boost activation remains managed externally by the active game mode.
     */
    @Override
    public void update(InputCommand command, double deltaTime) {
        if (deltaTime <= 0) {
            return;
        }
        if (command != null) {
            applyInput(new DriveInput(command.throttle(), command.brake(), command.steer(), command.nitro()), deltaTime);
        }
        update(deltaTime);
    }

    /**
     * Returns an immutable snapshot of the car's physical state.
     * Converts internal heading from radians to degrees to match {@link CarState}.
     */
    @Override
    public CarState getState() {
        return new CarState(
                getX(),
                0.0,
                getZ(),
                Math.toDegrees(getHeading()),
                speed,
                isDrifting()
        );
    }

    /**
     * Applies one frame of player/AI input (throttle and brake scale the force). Call before {@link #update}.
     * The nitro flag is NOT handled here: pass it to {@link ArcadeMode#setNitroInput}.
     */
    public void applyInput(DriveInput input, double deltaSeconds) {
        if (input.throttle() > 0) {
            accelerate(deltaSeconds * input.throttle());
        }
        if (input.brake() > 0) {
            brake(deltaSeconds * input.brake());
        }
        if (input.steer() != 0) {
            steer(input.steer(), deltaSeconds);
        }
    }

    // ------------------------------------------------------------------ simulation step

    @Override
    public void update(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }
        double max = getMaxSpeed();

        // coasting resistance (rolling + air), stronger off-road
        if (speed != 0) {
            double decel = baseDrag(speed) * surfaceDrag * deltaSeconds;
            speed = Math.abs(speed) <= decel ? 0 : speed - Math.signum(speed) * decel;
        }
        // bleed off over-speed (e.g. when nitro ends or after an engine downgrade)
        if (speed > max) {
            speed = Math.max(max, speed - 25.0 * deltaSeconds);
        }

        // grip: pull travel direction toward where the nose points
        double facing = speed >= 0 ? getHeading() : getHeading() + Math.PI;
        double absSpeed = Math.abs(speed);
        if (absSpeed < 1.0) {
            moveAngle = normalizeAngle(facing);
        } else {
            double diff = normalizeAngle(facing - moveAngle);
            double follow = 1.0 - Math.exp(-getGrip() * deltaSeconds);
            moveAngle = normalizeAngle(moveAngle + diff * follow);
        }
        slipAngle = Math.abs(normalizeAngle(facing - moveAngle));

        // sliding scrubs speed
        if (slipAngle > 0.01 && absSpeed > 0) {
            double scrub = 0.8 * Math.sin(Math.min(slipAngle, Math.PI / 2)) * deltaSeconds;
            speed -= speed * Math.min(0.5, scrub);
            absSpeed = Math.abs(speed);
        }

        // drift measure
        double speedFraction = absSpeed / max;
        if (speed > 0 && speedFraction >= DRIFT_MIN_SPEED_FRACTION && slipAngle > DRIFT_SLIP_THRESHOLD) {
            driftAmount = Math.min(1.0, (slipAngle - DRIFT_SLIP_THRESHOLD) / 0.45);
        } else {
            driftAmount = 0;
        }

        // integrate position
        setPosition(getX() + Math.sin(moveAngle) * absSpeed * deltaSeconds,
                getZ() + Math.cos(moveAngle) * absSpeed * deltaSeconds);
    }

    // ------------------------------------------------------------------ state getters / hooks

    /** Slip angle in radians (0 = perfectly gripped). */
    public double getSlipAngle() {
        return slipAngle;
    }

    /** 0..1 intensity of the current drift; 0 when not drifting. */
    public double getDriftAmount() {
        return driftAmount;
    }

    public boolean isDrifting() {
        return driftAmount > 0;
    }

    /** Direction of travel in radians (same convention as heading). */
    public double getTravelAngle() {
        return moveAngle;
    }

    /** Speed multiplier applied to top speed and acceleration (1 = none). Set by ArcadeMode for nitro. */
    public void setBoostMultiplier(double multiplier) {
        this.boostMultiplier = Math.max(1.0, Math.min(2.0, multiplier));
    }

    public double getBoostMultiplier() {
        return boostMultiplier;
    }

    /**
     * Track-surface hook for Person 1: asphalt = (1, 1), grass/gravel e.g. (0.5, 3).
     * @param gripMultiplier multiplies grip, clamped to [0.1, 1.5]
     * @param dragMultiplier multiplies coasting resistance, clamped to [0.5, 6]
     */
    public void setSurface(double gripMultiplier, double dragMultiplier) {
        this.surfaceGrip = Math.max(0.1, Math.min(1.5, gripMultiplier));
        this.surfaceDrag = Math.max(0.5, Math.min(6.0, dragMultiplier));
    }

    /** Directly sets the signed forward speed (clamped); used for grid starts and collision responses. */
    public void setSpeed(double speed) {
        double limit = getMaxSpeed() * 1.5;
        this.speed = Math.max(-limit, Math.min(limit, speed));
    }

    /** Places the car on the grid: position + heading, stationary, no drift. */
    public void placeAt(double x, double z, double heading) {
        setPosition(x, z);
        setHeading(heading);
        this.moveAngle = getHeading();
        this.speed = 0;
        this.slipAngle = 0;
        this.driftAmount = 0;
        this.boostMultiplier = 1.0;
    }

    // ------------------------------------------------------------------ Collidable

    public double getRadius() {
        return COLLISION_RADIUS;
    }

    /** Bounding box of the car body at its current position and heading. */
    public Bounds getBounds() {
        double s = Math.abs(Math.sin(getHeading()));
        double c = Math.abs(Math.cos(getHeading()));
        double ex = s * HALF_LENGTH + c * HALF_WIDTH;
        double ez = c * HALF_LENGTH + s * HALF_WIDTH;
        return new Bounds(getX() - ex, getX() + ex, getZ() - ez, getZ() + ez);
    }

    /**
     * Checks circle overlap against another {@link Car}.
     * Non-{@code Car} collidables do not expose position or radius via {@link Collidable}, so
     * external collision managers evaluate those and pass the outcome to {@link #onCollision(CollisionResult)}.
     */
    @Override
    public CollisionResult checkCollision(Collidable other) {
        if (!(other instanceof Car otherCar) || otherCar == this) {
            return new CollisionResult(false, 0.0, 0.0, 0.0);
        }
        double nx = getX() - otherCar.getX();
        double nz = getZ() - otherCar.getZ();
        double dist = Math.hypot(nx, nz);
        double minDist = getRadius() + otherCar.getRadius();
        if (dist >= minDist) {
            return new CollisionResult(false, 0.0, 0.0, 0.0);
        }
        if (dist < 1e-6) {
            nx = -Math.sin(getHeading());
            nz = -Math.cos(getHeading());
        } else {
            nx /= dist;
            nz /= dist;
        }
        double overlap = minDist - dist;
        return new CollisionResult(true, nx * overlap, nz * overlap, DEFAULT_COLLISION_SPEED_LOSS);
    }

    /**
     * Applies collision response (bookkeeping, separation, velocity reflection, and speed loss).
     * {@code speedLossFactor} is interpreted as the fraction of speed lost in [0.0, 1.0].
     */
    @Override
    public void onCollision(CollisionResult result) {
        if (result == null || !result.collided()) {
            return;
        }
        collisionCount++;
        lastImpactSpeed = Math.abs(speed);

        double loss = Math.max(0.0, Math.min(1.0, result.speedLossFactor()));
        double retention = 1.0 - loss;
        double bounceMag = Math.hypot(result.bounceX(), result.bounceZ());
        if (bounceMag > 1e-6) {
            double nx = result.bounceX() / bounceMag;
            double nz = result.bounceZ() / bounceMag;
            double separation = Math.min(bounceMag, 2.0 * COLLISION_RADIUS);
            setPosition(getX() + nx * separation, getZ() + nz * separation);
            reflectVelocity(nx, nz, retention);
        } else {
            speed *= retention;
            driftAmount = 0;
        }
    }

    /**
     * Legacy notification helper: records the hit without applying physics.
     */
    public void onCollision(Collidable other, double impactSpeed) {
        collisionCount++;
        lastImpactSpeed = Math.max(0, impactSpeed);
    }

    public int getCollisionCount() {
        return collisionCount;
    }

    public double getLastImpactSpeed() {
        return lastImpactSpeed;
    }

    /**
     * Arcade collision response when colliding with another {@link Collidable}.
     * Uses geometry directly when {@code other} is a {@link Car} or {@link GameObject};
     * otherwise applies speed retention because {@link Collidable} does not expose position or radius.
     */
    public void bounceFrom(Collidable other, double speedRetention) {
        if (other instanceof Car otherCar) {
            bounceFrom(otherCar.getX(), otherCar.getZ(), otherCar.getRadius(), speedRetention);
        } else if (other instanceof GameObject go) {
            bounceFrom(go.getX(), go.getZ(), COLLISION_RADIUS, speedRetention);
        } else {
            double retention = Math.max(0.0, Math.min(1.0, speedRetention));
            speed *= retention;
            driftAmount = 0;
        }
    }

    /**
     * Arcade collision response: separates this car from an obstacle circle at
     * {@code (otherX, otherZ)} with {@code otherRadius}, reflects velocity about the
     * contact normal, and keeps {@code speedRetention} (0..1) of the speed.
     */
    public void bounceFrom(double otherX, double otherZ, double otherRadius, double speedRetention) {
        double retention = Math.max(0.0, Math.min(1.0, speedRetention));
        double nx = getX() - otherX;
        double nz = getZ() - otherZ;
        double dist = Math.hypot(nx, nz);
        if (dist < 1e-6) {                       // exactly overlapping: push backwards
            nx = -Math.sin(getHeading());
            nz = -Math.cos(getHeading());
            dist = 1.0;
        }
        nx /= dist;
        nz /= dist;

        double minDist = getRadius() + Math.max(0.0, otherRadius);
        if (dist < minDist) {
            setPosition(otherX + nx * minDist, otherZ + nz * minDist);
        }

        reflectVelocity(nx, nz, retention);
    }

    private void reflectVelocity(double nx, double nz, double retention) {
        double vx = Math.sin(moveAngle) * Math.abs(speed);
        double vz = Math.cos(moveAngle) * Math.abs(speed);
        double vn = vx * nx + vz * nz;
        if (vn < 0) {                            // moving into the obstacle: reflect
            vx -= 2 * vn * nx;
            vz -= 2 * vn * nz;
        }
        double newSpeed = Math.hypot(vx, vz) * retention;
        if (newSpeed > 0.01) {
            moveAngle = Math.atan2(vx, vz);
        }
        double forwardDot = vx * Math.sin(getHeading()) + vz * Math.cos(getHeading());
        speed = forwardDot >= 0 ? newSpeed : -Math.min(newSpeed, getMaxSpeed() * REVERSE_SPEED_FRACTION);
        driftAmount = 0;
    }

    // ------------------------------------------------------------------ Upgradeable

    /**
     * Increases the requested upgrade by one level, up to {@link UpgradeType#MAX_LEVEL}.
     *
     * @return {@code true} if upgraded; {@code false} for invalid types or if already at max level
     */
    @Override
    public boolean applyUpgrade(String upgradeType) {
        final UpgradeType type;
        try {
            type = UpgradeType.fromName(upgradeType);
        } catch (IllegalArgumentException e) {
            return false;
        }
        int current = level(type);
        if (current >= UpgradeType.MAX_LEVEL) {
            return false;
        }
        upgrades.put(type, current + 1);
        return true;
    }

    /** Legacy helper setting an explicit upgrade level (clamped to 0..{@link UpgradeType#MAX_LEVEL}). */
    public void applyUpgrade(String upgradeType, int level) {
        applyUpgrade(UpgradeType.fromName(upgradeType), level);
    }

    /** Type-safe variant; level is clamped to 0..{@link UpgradeType#MAX_LEVEL}. */
    public void applyUpgrade(UpgradeType type, int level) {
        upgrades.put(type, Math.max(0, Math.min(UpgradeType.MAX_LEVEL, level)));
    }

    @Override
    public int getUpgradeLevel(String upgradeType) {
        return level(UpgradeType.fromName(upgradeType));
    }

    public int getUpgradeLevel(UpgradeType type) {
        return level(type);
    }

    private int level(UpgradeType type) {
        return upgrades.get(type);
    }

    @Override
    public String toString() {
        return name + " (" + type + ")";
    }
}
