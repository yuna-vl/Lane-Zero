package com.lanezero.ai;

import com.lanezero.ai.AIModels.AICarState;
import com.lanezero.ai.AIModels.AICommand;
import com.lanezero.ai.AIModels.Waypoint;

import java.util.List;
import java.util.Random;

/**
 * Pure-Java waypoint-following AI driver with difficulty scaling and collision recovery.
 */
public class AIController {

    private static final double WAYPOINT_REACH_RADIUS = 5.0;
    private static final double STUCK_SPEED_THRESHOLD = 1.2;
    private static final double STUCK_TRIGGER_SECONDS = 1.5;
    private static final double REVERSE_PHASE_SECONDS = 0.75;
    private static final double REAIM_PHASE_SECONDS = 1.25;
    private static final double SHARP_TURN_RADIANS = 0.75;

    private final List<Waypoint> waypoints;
    private final Difficulty difficulty;
    private final Random random;

    private int currentWaypointIndex;
    private int lapsCompleted;
    private double stuckTimer;
    private boolean recovering;
    private double recoveryTimer;

    public AIController(List<Waypoint> waypoints, Difficulty difficulty) {
        this(waypoints, difficulty, 42L);
    }

    public AIController(List<Waypoint> waypoints, Difficulty difficulty, long randomSeed) {
        if (waypoints == null || waypoints.isEmpty()) {
            throw new IllegalArgumentException("AIController requires at least one waypoint.");
        }
        this.waypoints = List.copyOf(waypoints);
        this.difficulty = difficulty == null ? Difficulty.MEDIUM : difficulty;
        this.random = new Random(randomSeed);
    }

    /**
     * Computes steering, throttle, brake, and nitro for the car's current state.
     */
    public AICommand update(AICarState car, double deltaTime) {
        if (car == null) {
            throw new IllegalArgumentException("Car state cannot be null.");
        }
        double dt = Math.max(0.0, deltaTime);

        // Step 1: Check if the car has reached the current waypoint; if so, switch to the next one.
        advanceWaypointIfClose(car);

        Waypoint target = waypoints.get(currentWaypointIndex);
        double dx = target.x() - car.x();
        double dy = target.y() - car.y();
        double distanceToTarget = Math.hypot(dx, dy);

        // Step 2: Compute the angle from the car to the waypoint and find the shortest turn (-PI to +PI).
        double targetAngle = Math.atan2(dy, dx);
        double angleDiff = normalizeAngle(targetAngle - car.heading());

        // Step 3: Detect if the car is stuck (almost stopped for ~1.5s while far from the waypoint).
        if (!recovering) {
            if (Math.abs(car.speed()) < STUCK_SPEED_THRESHOLD && distanceToTarget > WAYPOINT_REACH_RADIUS) {
                stuckTimer += dt;
                if (stuckTimer >= STUCK_TRIGGER_SECONDS) {
                    recovering = true;
                    recoveryTimer = 0.0;
                    stuckTimer = 0.0;
                }
            } else {
                stuckTimer = 0.0;
            }
        }

        // Step 4: During collision recovery, reverse while turning the nose, then pull forward re-aimed.
        if (recovering) {
            recoveryTimer += dt;
            if (recoveryTimer < REVERSE_PHASE_SECONDS) {
                double reverseSteer = -Math.signum(angleDiff) * 0.7;
                if (reverseSteer == 0.0) {
                    reverseSteer = 0.5;
                }
                return new AICommand(0.0, 0.85, reverseSteer, false);
            }
            if (recoveryTimer < REAIM_PHASE_SECONDS) {
                double forwardSteer = clamp(angleDiff / (Math.PI / 3.0), -1.0, 1.0);
                return new AICommand(0.65, 0.0, forwardSteer, false);
            }
            recovering = false;
            recoveryTimer = 0.0;
        }

        // Step 5: Steer smoothly toward the target angle, scaled by difficulty accuracy.
        double steer = clamp(angleDiff / (Math.PI / 3.0), -1.0, 1.0) * difficulty.getSteeringAccuracy();

        // Add occasional small seeded steering mistakes on lower difficulties so driving feels natural.
        if (random.nextDouble() < difficulty.getMistakeChance()) {
            double wobble = (random.nextDouble() * 2.0 - 1.0) * difficulty.getMistakeAmplitude();
            steer = clamp(steer + wobble, -1.0, 1.0);
        }

        // Step 6: Slow down before sharp turns or if approaching a sharp upcoming corner.
        double upcomingTurn = estimateUpcomingCornerAngle();
        boolean sharpNow = Math.abs(angleDiff) > SHARP_TURN_RADIANS;
        boolean sharpAhead = distanceToTarget < 18.0 && upcomingTurn > SHARP_TURN_RADIANS;

        double desiredSpeed = difficulty.getMaxSpeed();
        if (sharpNow) {
            desiredSpeed *= 0.45;
        } else if (sharpAhead) {
            desiredSpeed *= 0.65;
        }

        double throttle;
        double brake;
        if (car.speed() > desiredSpeed + 1.5) {
            throttle = 0.0;
            brake = sharpNow ? 0.75 : 0.45;
        } else if (car.speed() >= desiredSpeed) {
            throttle = 0.25;
            brake = 0.0;
        } else {
            throttle = sharpNow ? 0.45 : 1.0;
            brake = 0.0;
        }

        // Step 7: Activate nitro only on straightaways when allowed by difficulty.
        boolean useNitro = difficulty.isNitroAllowed()
                && !sharpNow
                && !sharpAhead
                && Math.abs(angleDiff) < 0.20
                && car.speed() < difficulty.getMaxSpeed() * 0.92;

        return new AICommand(throttle, brake, clamp(steer, -1.0, 1.0), useNitro);
    }

    private void advanceWaypointIfClose(AICarState car) {
        int checks = 0;
        while (checks < waypoints.size()) {
            Waypoint current = waypoints.get(currentWaypointIndex);
            double distance = Math.hypot(current.x() - car.x(), current.y() - car.y());
            if (distance > WAYPOINT_REACH_RADIUS) {
                break;
            }
            int nextIndex = (currentWaypointIndex + 1) % waypoints.size();
            if (nextIndex == 0) {
                lapsCompleted++;
            }
            currentWaypointIndex = nextIndex;
            checks++;
        }
    }

    private double estimateUpcomingCornerAngle() {
        if (waypoints.size() < 3) {
            return 0.0;
        }
        int prevIndex = (currentWaypointIndex - 1 + waypoints.size()) % waypoints.size();
        int nextIndex = (currentWaypointIndex + 1) % waypoints.size();

        Waypoint prev = waypoints.get(prevIndex);
        Waypoint curr = waypoints.get(currentWaypointIndex);
        Waypoint next = waypoints.get(nextIndex);

        double leg1 = Math.atan2(curr.y() - prev.y(), curr.x() - prev.x());
        double leg2 = Math.atan2(next.y() - curr.y(), next.x() - curr.x());
        return Math.abs(normalizeAngle(leg2 - leg1));
    }

    private static double normalizeAngle(double angle) {
        while (angle > Math.PI) {
            angle -= 2.0 * Math.PI;
        }
        while (angle < -Math.PI) {
            angle += 2.0 * Math.PI;
        }
        return angle;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    public int getCurrentWaypointIndex() {
        return currentWaypointIndex;
    }

    public int getLapsCompleted() {
        return lapsCompleted;
    }

    public boolean isRecovering() {
        return recovering;
    }
}
