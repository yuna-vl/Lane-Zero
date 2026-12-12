package com.lanezero.car;

import com.lanezero.model.*;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * PERSON 2. Arcade rules: nitro, drift bonus and forgiving collisions. Implements the team's
 * shared {@link GameMode}.
 *
 * <ul>
 *   <li><b>Nitro</b>: a 0..1 tank that fills while the car drifts. {@link #activateNitro(Drivable)}
 *       (needs at least {@link #NITRO_MIN_ACTIVATION}) boosts top speed/acceleration via
 *       {@link Car#setBoostMultiplier(double)} until the tank is empty or
 *       {@link #deactivateNitro(Drivable)} is called. The NITRO upgrade enlarges the tank's burn time.</li>
 *   <li><b>Drift bonus</b>: points accumulate while drifting; when the drift ends (and lasted at least
 *       {@link #MIN_DRIFT_SECONDS}) they are banked with a chain multiplier.</li>
 *   <li><b>Collisions</b>: never penalised. The car bounces off, keeps part of its speed and loses its
 *       pending drift points and chain.</li>
 * </ul>
 * <p><b>Team interface note:</b> {@link GameMode#applyRules(CarState, InputCommand, double)} only
 * provides a single {@link CarState} snapshot without a {@link Car} reference, per-car stats/upgrades,
 * or collision callbacks. Therefore {@code applyRules} applies standalone single-car arcade physics
 * and nitro/drift rules over stock sports-car handling figures, while multi-car tracking,
 * {@link UpgradeType#NITRO} tank capacity scaling, and collision handling remain available through
 * the {@link Car}-based helper methods below.</p>
 */
public class ArcadeMode implements GameMode {

    public static final String NAME = "Arcade";
    public static final double NITRO_MIN_ACTIVATION = 0.20;
    public static final double NITRO_BOOST = 1.35;
    /** Tank fraction burnt per second at capacity 1.0 (so a full tank lasts ~3 s). */
    public static final double NITRO_BURN_PER_SECOND = 1.0 / 3.0;
    /** Tank fraction gained per second of full-intensity drifting. */
    public static final double NITRO_DRIFT_CHARGE_PER_SECOND = 0.20;
    public static final double DRIFT_POINTS_PER_SECOND = 100.0;
    public static final double MIN_DRIFT_SECONDS = 0.5;
    /** Gap after which a finished drift no longer extends the chain. */
    public static final double CHAIN_WINDOW_SECONDS = 3.0;
    /** Time without drifting before a drift counts as finished (bridges brief grip flickers). */
    public static final double DRIFT_GRACE_SECONDS = 0.25;
    public static final double COLLISION_SPEED_RETENTION = 0.65;

    private static final class State {
        double nitro;
        boolean nitroActive;
        double driftTime;
        double pendingPoints;
        double sinceDriftSeconds;
        double sinceBankSeconds = Double.MAX_VALUE;
        int chain;
        long score;
        int collisions;
    }

    private final Map<Car, State> states = new IdentityHashMap<>();
    private final State standaloneState = new State();

    @Override
    public String getName() {
        return NAME;
    }

    /**
     * Applies arcade driving, nitro, and drift-scoring rules to a standalone {@link CarState}
     * snapshot using stock sports-car reference stats.
     */
    @Override
    public CarState applyRules(CarState currentState, InputCommand command, double deltaTime) {
        if (currentState == null) {
            return new CarState(0.0, 0.0, 0.0, 0.0, 0.0, false);
        }
        if (deltaTime <= 0) {
            return currentState;
        }

        double throttle = command == null ? 0.0 : clamp(command.throttle(), 0.0, 1.0);
        double brake = command == null ? 0.0 : clamp(command.brake(), 0.0, 1.0);
        double steer = command == null ? 0.0 : clamp(command.steer(), -1.0, 1.0);
        boolean nitroHeld = command != null && command.nitro();

        // Update standalone drift scoring and nitro charge/burn
        standaloneState.sinceBankSeconds += deltaTime;
        if (standaloneState.sinceBankSeconds > CHAIN_WINDOW_SECONDS) {
            standaloneState.chain = 0;
        }

        CarStats ref = SportsCar.DEFAULT_STATS;
        double speed = currentState.speed();
        if (currentState.drifting()) {
            double speedFactor = Math.min(1.0, Math.abs(speed) / ref.maxSpeed());
            standaloneState.driftTime += deltaTime;
            standaloneState.sinceDriftSeconds = 0;
            standaloneState.pendingPoints += DRIFT_POINTS_PER_SECOND * speedFactor * deltaTime;
            standaloneState.nitro = Math.min(1.0, standaloneState.nitro + NITRO_DRIFT_CHARGE_PER_SECOND * deltaTime);
        } else if (standaloneState.driftTime > 0 || standaloneState.pendingPoints > 0) {
            standaloneState.sinceDriftSeconds += deltaTime;
            if (standaloneState.sinceDriftSeconds >= DRIFT_GRACE_SECONDS) {
                bankDrift(standaloneState);
            }
        }

        if (nitroHeld && (standaloneState.nitroActive || standaloneState.nitro >= NITRO_MIN_ACTIVATION)) {
            standaloneState.nitroActive = true;
        } else if (!nitroHeld) {
            standaloneState.nitroActive = false;
        }

        if (standaloneState.nitroActive) {
            standaloneState.nitro -= NITRO_BURN_PER_SECOND * deltaTime;
            if (standaloneState.nitro <= 0) {
                standaloneState.nitro = 0;
                standaloneState.nitroActive = false;
            }
        }

        double boost = standaloneState.nitroActive ? NITRO_BOOST : 1.0;
        double maxSpeed = ref.maxSpeed() * boost;
        double accel = ref.acceleration() * boost;

        if (throttle > 0) {
            double effDt = deltaTime * throttle;
            if (speed < 0) {
                speed = Math.min(0.0, speed + ref.brakeForce() * effDt);
            } else {
                double ratio = Math.min(1.0, speed / maxSpeed);
                double taper = 1.0 - ratio * ratio;
                double drag = 3.0 + 0.02 * Math.abs(speed);
                speed = Math.min(maxSpeed, speed + (accel * taper + drag) * effDt);
            }
        }
        if (brake > 0) {
            double effDt = deltaTime * brake;
            if (speed > 0) {
                speed = Math.max(0.0, speed - ref.brakeForce() * effDt);
            } else {
                double reverseMax = -maxSpeed * Car.REVERSE_SPEED_FRACTION;
                speed = Math.max(reverseMax, speed - accel * 0.5 * effDt);
            }
        }
        if (speed != 0) {
            double decel = (3.0 + 0.02 * Math.abs(speed)) * deltaTime;
            speed = Math.abs(speed) <= decel ? 0.0 : speed - Math.signum(speed) * decel;
        }
        if (speed > maxSpeed) {
            speed = Math.max(maxSpeed, speed - 25.0 * deltaTime);
        }

        double headingRad = Math.toRadians(currentState.heading());
        if (steer != 0) {
            double absSpeed = Math.abs(speed);
            double lowSpeed = Math.min(1.0, absSpeed / 5.0);
            double highSpeed = 1.0 - 0.4 * Math.min(1.0, absSpeed / maxSpeed);
            double reverse = speed < 0 ? -1.0 : 1.0;
            headingRad = GameObject.normalizeAngle(
                    headingRad + steer * ref.steeringRate() * lowSpeed * highSpeed * reverse * deltaTime);
        } else {
            headingRad = GameObject.normalizeAngle(headingRad);
        }

        double travelAngle = speed >= 0 ? headingRad : headingRad + Math.PI;
        double absSpeed = Math.abs(speed);
        double nextX = currentState.x() + Math.sin(travelAngle) * absSpeed * deltaTime;
        double nextZ = currentState.z() + Math.cos(travelAngle) * absSpeed * deltaTime;
        boolean drifting = speed > ref.maxSpeed() * Car.DRIFT_MIN_SPEED_FRACTION && Math.abs(steer) >= 0.75;

        return new CarState(nextX, currentState.y(), nextZ, Math.toDegrees(headingRad), speed, drifting);
    }

    public void onRaceStart(List<Drivable> cars) {
        states.clear();
        resetState(standaloneState);
        for (Drivable d : cars) {
            if (d instanceof Car car) {
                car.setBoostMultiplier(1.0);
                states.put(car, new State());
            }
        }
    }

    public void update(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }
        for (Map.Entry<Car, State> e : states.entrySet()) {
            step(e.getKey(), e.getValue(), deltaSeconds);
        }
    }

    private void step(Car car, State s, double dt) {
        s.sinceBankSeconds += dt;
        if (s.sinceBankSeconds > CHAIN_WINDOW_SECONDS) {
            s.chain = 0;
        }

        // ---- drift accounting
        if (car.isDrifting()) {
            double intensity = car.getDriftAmount();
            double speedFactor = Math.min(1.0, Math.abs(car.getSpeed()) / car.getMaxSpeed());
            s.driftTime += dt;
            s.sinceDriftSeconds = 0;
            s.pendingPoints += DRIFT_POINTS_PER_SECOND * intensity * speedFactor * dt;
            s.nitro = Math.min(1.0, s.nitro + NITRO_DRIFT_CHARGE_PER_SECOND * intensity * dt);
        } else if (s.driftTime > 0 || s.pendingPoints > 0) {
            s.sinceDriftSeconds += dt;
            if (s.sinceDriftSeconds >= DRIFT_GRACE_SECONDS) {
                bankDrift(s);
            }
        }

        // ---- nitro burn
        if (s.nitroActive) {
            s.nitro -= NITRO_BURN_PER_SECOND / car.getNitroCapacity() * dt;
            if (s.nitro <= 0) {
                s.nitro = 0;
                s.nitroActive = false;
            }
        }
        car.setBoostMultiplier(s.nitroActive ? NITRO_BOOST : 1.0);
    }

    private void bankDrift(State s) {
        if (s.driftTime >= MIN_DRIFT_SECONDS && s.pendingPoints > 0) {
            s.chain++;
            double multiplier = 1.0 + 0.5 * Math.min(s.chain - 1, 4);
            s.score += Math.round(s.pendingPoints * multiplier);
            s.sinceBankSeconds = 0;
        }
        s.driftTime = 0;
        s.pendingPoints = 0;
        s.sinceDriftSeconds = 0;
    }

    /**
     * Legacy collision hook: records hit, bounces off {@code other}, and wipes pending drift.
     */
    public void onCollision(Drivable car, Collidable other, double impactSpeed) {
        if (!(car instanceof Car c)) {
            return;
        }
        State s = states.get(c);
        c.onCollision(other, impactSpeed);
        c.bounceFrom(other, COLLISION_SPEED_RETENTION);
        if (s != null) {
            s.collisions++;
            s.pendingPoints = 0;      // crash wipes the unbanked drift ...
            s.driftTime = 0;
            s.chain = 0;              // ... and the chain; banked score and nitro are kept
        }
    }

    /**
     * Team {@link CollisionResult} collision hook: applies collision response once on {@code car}
     * and wipes pending drift points and chain without double-penalising speed.
     */
    public void onCollision(Drivable car, CollisionResult result) {
        if (!(car instanceof Car c) || result == null || !result.collided()) {
            return;
        }
        c.onCollision(result);
        State s = states.get(c);
        if (s != null) {
            s.collisions++;
            s.pendingPoints = 0;
            s.driftTime = 0;
            s.chain = 0;
        }
    }

    public void onRaceEnd() {
        for (Map.Entry<Car, State> e : states.entrySet()) {
            bankDrift(e.getValue());
            e.getKey().setBoostMultiplier(1.0);
            e.getValue().nitroActive = false;
        }
        bankDrift(standaloneState);
        standaloneState.nitroActive = false;
    }

    public boolean isCollisionPenalised() {
        return false;
    }

    // ------------------------------------------------------------------ input-facing API

    /** Starts nitro if the tank holds at least {@link #NITRO_MIN_ACTIVATION}. @return true if now active. */
    public boolean activateNitro(Drivable car) {
        State s = stateOf(car);
        if (s == null) {
            return false;
        }
        if (!s.nitroActive && s.nitro >= NITRO_MIN_ACTIVATION) {
            s.nitroActive = true;
        }
        return s.nitroActive;
    }

    /** Per-frame nitro key state from InputHandler / AIController: pressed = try to burn, released = stop. */
    public void setNitroInput(Drivable car, boolean pressed) {
        if (pressed) {
            activateNitro(car);
        } else {
            deactivateNitro(car);
        }
    }

    public void deactivateNitro(Drivable car) {
        State s = stateOf(car);
        if (s != null) {
            s.nitroActive = false;
        }
    }

    // ------------------------------------------------------------------ HUD-facing API (read-only)

    /** Nitro tank 0..1 (for Person 4's RaceHud). */
    public double getNitroLevel(Drivable car) {
        State s = stateOf(car);
        return s == null ? 0 : s.nitro;
    }

    public boolean isNitroActive(Drivable car) {
        State s = stateOf(car);
        return s != null && s.nitroActive;
    }

    /** Banked drift score. */
    public long getScore(Drivable car) {
        State s = stateOf(car);
        return s == null ? 0 : s.score;
    }

    /** Points of the drift in progress, not yet banked. */
    public long getPendingDriftPoints(Drivable car) {
        State s = stateOf(car);
        return s == null ? 0 : Math.round(s.pendingPoints);
    }

    public int getDriftChain(Drivable car) {
        State s = stateOf(car);
        return s == null ? 0 : s.chain;
    }

    public int getCollisionCount(Drivable car) {
        State s = stateOf(car);
        return s == null ? 0 : s.collisions;
    }

    /** Nitro level [0..1] for the standalone {@link #applyRules} path. */
    public double getStandaloneNitroLevel() {
        return standaloneState.nitro;
    }

    /** Whether nitro boost is currently active in the standalone {@link #applyRules} path. */
    public boolean isStandaloneNitroActive() {
        return standaloneState.nitroActive;
    }

    /** Banked drift score for the standalone {@link #applyRules} path. */
    public long getStandaloneScore() {
        return standaloneState.score;
    }

    private State stateOf(Drivable car) {
        return car instanceof Car c ? states.get(c) : null;
    }

    private static void resetState(State s) {
        s.nitro = 0;
        s.nitroActive = false;
        s.driftTime = 0;
        s.pendingPoints = 0;
        s.sinceDriftSeconds = 0;
        s.sinceBankSeconds = Double.MAX_VALUE;
        s.chain = 0;
        s.score = 0;
        s.collisions = 0;
    }

    private static double clamp(double value, double min, double max) {
        return Double.isNaN(value) ? min : Math.max(min, Math.min(max, value));
    }
}
