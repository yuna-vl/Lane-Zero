package com.lanezero.car;

import static org.junit.jupiter.api.Assertions.*;

import com.lanezero.model.CarState;
import com.lanezero.model.Collidable;
import com.lanezero.model.CollisionResult;
import com.lanezero.model.Drivable;
import com.lanezero.model.GameMode;
import com.lanezero.model.InputCommand;
import java.util.List;
import org.junit.jupiter.api.Test;

class ArcadeModeTest {

    private static final double DT = 1.0 / 60;

    private record TestWall(double x, double z, double radius) implements Collidable {
        @Override
        public CollisionResult checkCollision(Collidable other) {
            return new CollisionResult(false, 0, 0, 0);
        }

        @Override
        public void onCollision(CollisionResult result) {
        }
    }

    private static TestWall wallAt(double x, double z) {
        return new TestWall(x, z, 1.0);
    }

    /** Drives a muscle car into a sustained drift, ticking the mode every frame. */
    private static void driftFor(ArcadeMode mode, Car car, double seconds) {
        for (int i = 0; i < (int) (seconds / DT); i++) {
            car.accelerate(DT);
            car.steer(1, DT);
            car.update(DT);
            mode.update(DT);
        }
    }

    /** Straight driving: the drift dies out while the mode keeps ticking. */
    private static void cruise(ArcadeMode mode, Car car, double seconds) {
        for (int i = 0; i < (int) (seconds / DT); i++) {
            car.accelerate(DT);
            car.update(DT);
            mode.update(DT);
        }
    }

    private static Car fastMuscle() {
        Car car = new MuscleCar();
        car.setSpeed(car.getMaxSpeed() * 0.9);
        return car;
    }

    @Test
    void identifiesItselfAndIsForgiving() {
        ArcadeMode mode = new ArcadeMode();
        assertEquals("Arcade", mode.getName());
        assertFalse(mode.isCollisionPenalised());
    }

    @Test
    void unknownCarsHaveZeroState() {
        ArcadeMode mode = new ArcadeMode();
        Car car = new SportsCar();
        assertEquals(0, mode.getNitroLevel(car));
        assertEquals(0, mode.getScore(car));
        assertFalse(mode.activateNitro(car));
    }

    @Test
    void driftingFillsTheNitroTank() {
        ArcadeMode mode = new ArcadeMode();
        Car car = fastMuscle();
        mode.onRaceStart(List.<Drivable>of(car));
        assertEquals(0, mode.getNitroLevel(car));
        driftFor(mode, car, 3);
        assertTrue(mode.getNitroLevel(car) > 0.1, "nitro = " + mode.getNitroLevel(car));
        assertTrue(mode.getNitroLevel(car) <= 1.0);
    }

    @Test
    void nitroCannotStartWithAnAlmostEmptyTank() {
        ArcadeMode mode = new ArcadeMode();
        Car car = new SportsCar();
        mode.onRaceStart(List.<Drivable>of(car));
        assertFalse(mode.activateNitro(car));
        assertFalse(mode.isNitroActive(car));
    }

    @Test
    void nitroBoostsAndDrainsThenStops() {
        ArcadeMode mode = new ArcadeMode();
        Car car = fastMuscle();
        mode.onRaceStart(List.<Drivable>of(car));
        driftFor(mode, car, 6);
        cruise(mode, car, 2);
        assertFalse(car.isDrifting());
        assertTrue(mode.activateNitro(car));
        mode.update(DT);
        assertEquals(ArcadeMode.NITRO_BOOST, car.getBoostMultiplier(), 1e-9);

        double before = mode.getNitroLevel(car);
        cruise(mode, car, 0.5);
        assertTrue(mode.getNitroLevel(car) < before);

        cruise(mode, car, 10);
        assertEquals(0, mode.getNitroLevel(car), 1e-9);
        assertFalse(mode.isNitroActive(car));
        assertEquals(1.0, car.getBoostMultiplier(), 1e-9);
    }

    @Test
    void nitroUpgradeMakesTheBoostLastLonger() {
        ArcadeMode m1 = new ArcadeMode();
        ArcadeMode m2 = new ArcadeMode();
        Car stock = fastMuscle();
        Car upgraded = fastMuscle();
        upgraded.applyUpgrade(UpgradeType.NITRO, 5);
        m1.onRaceStart(List.<Drivable>of(stock));
        m2.onRaceStart(List.<Drivable>of(upgraded));
        driftFor(m1, stock, 8);
        driftFor(m2, upgraded, 8);
        assertEquals(m1.getNitroLevel(stock), m2.getNitroLevel(upgraded), 1e-9, "same handling, same charge");
        assertTrue(m1.activateNitro(stock));
        assertTrue(m2.activateNitro(upgraded));
        int framesStock = 0, framesUp = 0;
        while (m1.isNitroActive(stock) && framesStock < 6000) { m1.update(DT); framesStock++; }
        while (m2.isNitroActive(upgraded) && framesUp < 6000) { m2.update(DT); framesUp++; }
        assertTrue(framesUp > framesStock);
    }

    @Test
    void releasingTheNitroKeyStopsTheBoost() {
        ArcadeMode mode = new ArcadeMode();
        Car car = fastMuscle();
        mode.onRaceStart(List.<Drivable>of(car));
        driftFor(mode, car, 6);
        mode.setNitroInput(car, true);
        assertTrue(mode.isNitroActive(car));
        mode.setNitroInput(car, false);
        mode.update(DT);
        assertFalse(mode.isNitroActive(car));
        assertEquals(1.0, car.getBoostMultiplier());
    }

    @Test
    void finishedDriftBanksPointsOnce() {
        ArcadeMode mode = new ArcadeMode();
        Car car = fastMuscle();
        mode.onRaceStart(List.<Drivable>of(car));
        driftFor(mode, car, 3);
        assertTrue(mode.getPendingDriftPoints(car) > 0);
        assertEquals(0, mode.getScore(car), "nothing banked while still sliding");

        // straighten up: coast without steering until the drift ends
        for (int i = 0; i < 120; i++) {
            car.accelerate(DT);
            car.update(DT);
            mode.update(DT);
        }
        long score = mode.getScore(car);
        assertTrue(score > 0, "score = " + score);
        assertEquals(0, mode.getPendingDriftPoints(car));
        assertEquals(1, mode.getDriftChain(car));
        for (int i = 0; i < 120; i++) { car.accelerate(DT); car.update(DT); mode.update(DT); }
        assertEquals(score, mode.getScore(car), "banked only once");
    }

    @Test
    void collisionBouncesWithoutPenaltyAndWipesPendingDrift() {
        ArcadeMode mode = new ArcadeMode();
        Car car = fastMuscle();
        car.placeAt(0, 0, 0);
        car.setSpeed(50);
        mode.onRaceStart(List.<Drivable>of(car));
        driftFor(mode, car, 2);
        long pendingBefore = mode.getPendingDriftPoints(car);
        assertTrue(pendingBefore > 0);

        TestWall wall = wallAt(car.getX() + 0.5, car.getZ() + 0.5);
        double speedBefore = car.getSpeed();
        mode.onCollision(car, new CollisionResult(true, car.getX() - wall.x(), car.getZ() - wall.z(),
                1.0 - ArcadeMode.COLLISION_SPEED_RETENTION));

        assertEquals(1, car.getCollisionCount());
        assertEquals(1, mode.getCollisionCount(car));
        assertEquals(0, mode.getPendingDriftPoints(car));
        assertEquals(0, mode.getDriftChain(car));
        assertTrue(Math.abs(car.getSpeed()) < speedBefore, "speed lost");
        assertEquals(0, mode.getScore(car), "banked score is never removed by a crash");
    }

    @Test
    void collisionKeepsNitroTank() {
        ArcadeMode mode = new ArcadeMode();
        Car car = fastMuscle();
        car.placeAt(0, 0, 0);
        mode.onRaceStart(List.<Drivable>of(car));
        driftFor(mode, car, 4);
        double nitro = mode.getNitroLevel(car);
        mode.onCollision(car, new CollisionResult(true, 0.0, -1.0, 1.0 - ArcadeMode.COLLISION_SPEED_RETENTION));
        assertEquals(nitro, mode.getNitroLevel(car), 1e-9);
    }

    @Test
    void raceEndClearsBoost() {
        ArcadeMode mode = new ArcadeMode();
        Car car = fastMuscle();
        mode.onRaceStart(List.<Drivable>of(car));
        driftFor(mode, car, 6);
        mode.activateNitro(car);
        mode.update(DT);
        mode.onRaceEnd();
        assertEquals(1.0, car.getBoostMultiplier());
        assertFalse(mode.isNitroActive(car));
    }

    @Test
    void raceStartResetsPreviousRace() {
        ArcadeMode mode = new ArcadeMode();
        Car car = fastMuscle();
        mode.onRaceStart(List.<Drivable>of(car));
        driftFor(mode, car, 4);
        mode.onRaceStart(List.<Drivable>of(car));
        assertEquals(0, mode.getNitroLevel(car));
        assertEquals(0, mode.getScore(car));
    }

    @Test
    void nonCarDrivablesAreIgnoredSafely() {
        ArcadeMode mode = new ArcadeMode();
        Drivable stub = new Drivable() {
            @Override
            public void update(InputCommand command, double deltaTime) { }
            @Override
            public CarState getState() { return new CarState(0, 0, 0, 0, 0, false); }
        };
        mode.onRaceStart(List.of(stub));
        mode.update(DT);
        mode.onCollision(stub, new CollisionResult(true, 1.0, 0.0, 0.35));
        assertEquals(0, mode.getNitroLevel(stub));
    }

    @Test
    void applyRulesImplementsGameModeContractWithNitroAndDriftScoring() {
        GameMode mode = new ArcadeMode();
        ArcadeMode arcade = (ArcadeMode) mode;
        CarState state = new CarState(0, 0, 0, 0, 0, false);

        // Accelerate along +Z
        InputCommand fullGas = new InputCommand(1.0, 0.0, 0.0, false);
        for (int i = 0; i < 120; i++) {
            state = mode.applyRules(state, fullGas, DT);
        }
        assertTrue(state.speed() > 20.0);
        assertTrue(state.z() > 10.0);

        // Drift to charge nitro and accumulate pending points, then straighten to bank score
        CarState drifting = new CarState(state.x(), 0, state.z(), state.heading(), state.speed(), true);
        for (int i = 0; i < 180; i++) {
            drifting = mode.applyRules(new CarState(drifting.x(), 0, drifting.z(), drifting.heading(),
                    drifting.speed(), true), new InputCommand(1.0, 0.0, 0.3, false), DT);
        }
        assertTrue(arcade.getStandaloneNitroLevel() >= ArcadeMode.NITRO_MIN_ACTIVATION);

        // Straighten out past DRIFT_GRACE_SECONDS and activate nitro
        CarState boosted = drifting;
        for (int i = 0; i < 60; i++) {
            boosted = mode.applyRules(new CarState(boosted.x(), 0, boosted.z(), boosted.heading(),
                    boosted.speed(), false), new InputCommand(1.0, 0.0, 0.0, true), DT);
        }
        assertTrue(arcade.getStandaloneScore() > 0);
        assertTrue(arcade.isStandaloneNitroActive());
        assertTrue(boosted.speed() > SportsCar.DEFAULT_STATS.maxSpeed());
    }

    @Test
    void applyRulesHandlesNullAndZeroDeltaSafely() {
        ArcadeMode mode = new ArcadeMode();
        CarState state = new CarState(1, 0, 2, 45, 15, false);
        assertEquals(state, mode.applyRules(state, null, 0.0));
        CarState coasted = mode.applyRules(state, null, DT);
        assertTrue(coasted.speed() < 15.0);
        assertEquals(0.0, mode.applyRules(null, null, DT).speed());
    }

    @Test
    void multipleCarsKeepIndependentState() {
        ArcadeMode mode = new ArcadeMode();
        Car drifter = fastMuscle();
        Car cruiser = new SportsCar();
        cruiser.setSpeed(30);
        mode.onRaceStart(List.<Drivable>of(drifter, cruiser));
        for (int i = 0; i < 180; i++) {
            drifter.accelerate(DT);
            drifter.steer(1, DT);
            drifter.update(DT);
            cruiser.accelerate(DT);
            cruiser.update(DT);
            mode.update(DT);
        }
        assertTrue(mode.getNitroLevel(drifter) > 0);
        assertEquals(0, mode.getNitroLevel(cruiser));
    }
}
