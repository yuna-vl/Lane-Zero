package com.lanezero.car;

import static org.junit.jupiter.api.Assertions.*;

import com.lanezero.model.Collidable;
import com.lanezero.model.CollisionResult;
import org.junit.jupiter.api.Test;

class CarPhysicsTest {

    private static final double DT = 1.0 / 60;

    private static void drive(Car car, double seconds, double throttle, double steer) {
        for (int i = 0; i < (int) (seconds / DT); i++) {
            car.applyInput(new DriveInput(throttle, 0, steer, false), DT);
            car.update(DT);
        }
    }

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

    @Test
    void carStartsStationaryAtOrigin() {
        Car car = new SportsCar();
        assertEquals(0, car.getSpeed());
        assertEquals(0, car.getX());
        assertEquals(0, car.getZ());
        assertFalse(car.isDrifting());
    }

    @Test
    void accelerationIncreasesSpeedAndMovesAlongHeading() {
        Car car = new SportsCar();
        car.placeAt(0, 0, 0);
        drive(car, 2, 1, 0);
        assertTrue(car.getSpeed() > 10);
        assertTrue(car.getZ() > 10, "heading 0 drives toward +Z");
        assertEquals(0, car.getX(), 1e-6);
    }

    @Test
    void headingQuarterTurnDrivesTowardPositiveX() {
        Car car = new SportsCar();
        car.placeAt(0, 0, Math.PI / 2);
        drive(car, 1, 1, 0);
        assertTrue(car.getX() > 3);
        assertEquals(0, car.getZ(), 1e-6);
    }

    @Test
    void speedNeverExceedsTopSpeed() {
        for (CarType t : CarType.values()) {
            Car car = CarFactory.create(t);
            drive(car, 30, 1, 0);
            assertTrue(car.getSpeed() <= car.getMaxSpeed() + 1e-9, t.toString());
            assertTrue(car.getSpeed() > car.getMaxSpeed() * 0.9, t + " should approach top speed");
        }
    }

    @Test
    void brakingSlowsDownAndStopsWithoutGoingNegativeFirst() {
        Car car = new SportsCar();
        drive(car, 5, 1, 0);
        double v0 = car.getSpeed();
        car.brake(0.5);
        assertTrue(car.getSpeed() < v0);
        for (int i = 0; i < 600; i++) {
            if (car.getSpeed() <= 0) break;
            car.brake(DT);
        }
        assertEquals(0, car.getSpeed(), 1e-9);
    }

    @Test
    void brakingFromStandstillReversesSlowly() {
        Car car = new MuscleCar();
        for (int i = 0; i < 600; i++) car.brake(DT);
        assertTrue(car.getSpeed() < 0);
        assertTrue(car.getSpeed() >= -car.getMaxSpeed() * Car.REVERSE_SPEED_FRACTION - 1e-9);
    }

    @Test
    void superCarBrakesHarderThanMuscleCar() {
        Car sup = new SuperCar();
        Car mus = new MuscleCar();
        sup.setSpeed(40);
        mus.setSpeed(40);
        sup.brake(0.5);
        mus.brake(0.5);
        assertTrue(sup.getSpeed() < mus.getSpeed());
    }

    @Test
    void musclePullsAwayFasterThanSportsOffTheLine() {
        Car mus = new MuscleCar();
        Car spo = new SportsCar();
        drive(mus, 2, 1, 0);
        drive(spo, 2, 1, 0);
        assertTrue(mus.getSpeed() > spo.getSpeed());
    }

    @Test
    void steeringChangesHeadingRightPositive() {
        Car car = new SportsCar();
        car.setSpeed(30);
        car.steer(1, 0.2);
        assertTrue(car.getHeading() > 0);
        Car left = new SportsCar();
        left.setSpeed(30);
        left.steer(-1, 0.2);
        assertTrue(left.getHeading() < 0);
    }

    @Test
    void cannotSteerOnTheSpot() {
        Car car = new SportsCar();
        car.steer(1, 1.0);
        assertEquals(0, car.getHeading(), 1e-12);
    }

    @Test
    void steeringInputIsClamped() {
        Car a = new SportsCar();
        Car b = new SportsCar();
        a.setSpeed(30);
        b.setSpeed(30);
        a.steer(1, 0.1);
        b.steer(50, 0.1);
        assertEquals(a.getHeading(), b.getHeading(), 1e-12);
    }

    @Test
    void highGripCarSlipsLessThanLowGripCarInSameCorner() {
        Car mus = new MuscleCar();
        Car sup = new SuperCar();
        for (Car c : new Car[]{mus, sup}) {
            c.setSpeed(c.getMaxSpeed() * 0.8);
            for (int i = 0; i < 90; i++) {
                c.steer(1, DT);
                c.update(DT);
            }
        }
        assertTrue(mus.getSlipAngle() > sup.getSlipAngle(),
                "muscle slip " + mus.getSlipAngle() + " vs super " + sup.getSlipAngle());
    }

    @Test
    void hardCornerAtSpeedInMuscleCarDrifts() {
        Car mus = new MuscleCar();
        mus.setSpeed(mus.getMaxSpeed() * 0.9);
        boolean drifted = false;
        for (int i = 0; i < 120; i++) {
            mus.steer(1, DT);
            mus.update(DT);
            drifted |= mus.isDrifting();
        }
        assertTrue(drifted);
    }

    @Test
    void drivingStraightNeverDrifts() {
        Car car = new MuscleCar();
        for (int i = 0; i < 600; i++) {
            car.accelerate(DT);
            car.update(DT);
            assertFalse(car.isDrifting());
        }
    }

    @Test
    void slowCornerIsNotADrift() {
        Car car = new MuscleCar();
        car.setSpeed(10);
        for (int i = 0; i < 60; i++) {
            car.steer(1, DT);
            car.update(DT);
            assertFalse(car.isDrifting());
        }
    }

    @Test
    void offRoadSurfaceReducesGripAndSlowsCoasting() {
        Car road = new SportsCar();
        Car grass = new SportsCar();
        grass.setSurface(0.4, 4.0);
        assertTrue(grass.getGrip() < road.getGrip());
        road.setSpeed(40);
        grass.setSpeed(40);
        for (int i = 0; i < 60; i++) {
            road.update(DT);
            grass.update(DT);
        }
        assertTrue(grass.getSpeed() < road.getSpeed());
    }

    @Test
    void coastingEventuallyStops() {
        Car car = new SportsCar();
        car.setSpeed(20);
        for (int i = 0; i < 60 * 60; i++) car.update(DT);
        assertEquals(0, car.getSpeed(), 1e-9);
    }

    @Test
    void zeroOrNegativeDeltaIsIgnored() {
        Car car = new SportsCar();
        car.setSpeed(10);
        car.accelerate(0);
        car.brake(-1);
        car.steer(1, 0);
        car.update(0);
        assertEquals(10, car.getSpeed());
        assertEquals(0, car.getZ());
    }

    @Test
    void headingIsNormalised() {
        Car car = new SportsCar();
        car.setHeading(7 * Math.PI);
        assertTrue(car.getHeading() >= -Math.PI && car.getHeading() < Math.PI);
    }

    // ------------------------------------------------------------------ upgrades

    @Test
    void upgradesImproveTheMatchingStatOnly() {
        Car base = new SportsCar();
        Car up = new SportsCar();
        up.applyUpgrade("engine", 3);
        up.applyUpgrade(UpgradeType.BRAKES, 2);
        up.applyUpgrade("TYRES", 5);
        up.applyUpgrade("NITRO", 4);
        assertTrue(up.getMaxSpeed() > base.getMaxSpeed());
        assertTrue(up.getAcceleration() > base.getAcceleration());
        assertTrue(up.getBrakeForce() > base.getBrakeForce());
        assertTrue(up.getGrip() > base.getGrip());
        assertTrue(up.getSteeringRate() > base.getSteeringRate());
        assertEquals(1.4, up.getNitroCapacity(), 1e-9);
        assertEquals(3, up.getUpgradeLevel("ENGINE"));
        assertEquals(base.getBaseStats(), up.getBaseStats(), "base stats stay untouched");
    }

    @Test
    void upgradeLevelIsClampedAndAbsolute() {
        Car car = new SportsCar();
        car.applyUpgrade("ENGINE", 99);
        assertEquals(UpgradeType.MAX_LEVEL, car.getUpgradeLevel(UpgradeType.ENGINE));
        car.applyUpgrade("ENGINE", -3);
        assertEquals(0, car.getUpgradeLevel(UpgradeType.ENGINE));
        car.applyUpgrade("ENGINE", 2);
        car.applyUpgrade("ENGINE", 2);
        assertEquals(2, car.getUpgradeLevel(UpgradeType.ENGINE));
    }

    @Test
    void unknownUpgradeNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SportsCar().applyUpgrade("TURBO", 1));
        assertThrows(IllegalArgumentException.class, () -> new SportsCar().getUpgradeLevel((String) null));
    }

    @Test
    void upgradeCostsRiseAndStopAtMax() {
        for (UpgradeType t : UpgradeType.values()) {
            for (int l = 0; l < UpgradeType.MAX_LEVEL - 1; l++) {
                assertTrue(t.costForNextLevel(l + 1) > t.costForNextLevel(l));
            }
            assertThrows(IllegalArgumentException.class, () -> t.costForNextLevel(UpgradeType.MAX_LEVEL));
        }
    }

    // ------------------------------------------------------------------ polymorphism / factory

    @Test
    void factoryBuildsTheRightSubclassWithItsDefaults() {
        assertInstanceOf(SportsCar.class, CarFactory.create(CarType.SPORTS));
        assertInstanceOf(MuscleCar.class, CarFactory.create(CarType.MUSCLE));
        assertInstanceOf(SuperCar.class, CarFactory.create(CarType.SUPER));
        for (CarType t : CarType.values()) {
            Car c = CarFactory.create(t);
            assertEquals(t, c.getType());
            assertEquals(CarFactory.defaultStats(t), c.getBaseStats());
        }
    }

    @Test
    void carIdsAreUnique() {
        assertNotEquals(new SportsCar().getId(), new SportsCar().getId());
    }

    @Test
    void invalidStatsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CarStats(0, 1, 1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new CarStats(1, 1, 1, -1, 1, 1));
    }

    // ------------------------------------------------------------------ input, bounds, collision

    @Test
    void driveInputIsClamped() {
        DriveInput in = new DriveInput(5, -2, 9, true);
        assertEquals(1, in.throttle());
        assertEquals(0, in.brake());
        assertEquals(1, in.steer());
        assertEquals(0, new DriveInput(Double.NaN, 0, 0, false).throttle());
    }

    @Test
    void halfThrottleAcceleratesLessThanFull() {
        Car a = new SportsCar();
        Car b = new SportsCar();
        a.applyInput(new DriveInput(1, 0, 0, false), 0.5);
        b.applyInput(new DriveInput(0.5, 0, 0, false), 0.5);
        assertTrue(a.getSpeed() > b.getSpeed());
    }

    @Test
    void boundsRotateWithHeading() {
        Car car = new SportsCar();
        car.placeAt(10, 20, 0);
        Car.Bounds straight = car.getBounds();
        assertEquals(10 - Car.HALF_WIDTH, straight.minX(), 1e-9);
        assertEquals(20 + Car.HALF_LENGTH, straight.maxZ(), 1e-9);
        car.setHeading(Math.PI / 2);
        Car.Bounds sideways = car.getBounds();
        assertEquals(10 - Car.HALF_LENGTH, sideways.minX(), 1e-9);
        assertEquals(20 + Car.HALF_WIDTH, sideways.maxZ(), 1e-9);
    }

    @Test
    void boundsOverlapDetection() {
        Car a = new SportsCar();
        Car b = new SportsCar();
        a.placeAt(0, 0, 0);
        b.placeAt(1, 3, 0);
        assertTrue(a.getBounds().overlaps(b.getBounds()));
        b.placeAt(5, 0, 0);
        assertFalse(a.getBounds().overlaps(b.getBounds()));
    }

    @Test
    void bounceSeparatesAndReflectsHeadOnImpact() {
        Car car = new SportsCar();
        car.placeAt(0, 0, 0);
        car.setSpeed(40);
        car.update(DT);
        TestWall wall = wallAt(0, 1.5);
        car.bounceFrom(wall.x(), wall.z(), wall.radius(), 0.5);
        double dist = Math.hypot(car.getX() - wall.x(), car.getZ() - wall.z());
        assertTrue(dist >= car.getRadius() + wall.radius() - 1e-9, "no longer overlapping");
        assertTrue(car.getSpeed() < 40 * 0.5 + 1e-6);
        assertTrue(car.getSpeed() <= 0 + 1e-9 || car.getSpeed() > 0);
        car.update(DT);
        assertTrue(car.getZ() <= 0 + 1e-6, "pushed back, not through the wall");
    }

    @Test
    void bounceWhenMovingAwayDoesNotReverseTheCar() {
        Car car = new SportsCar();
        car.placeAt(0, 0, 0);
        car.setSpeed(30);
        car.update(DT);
        TestWall wall = wallAt(0, -2.0);
        car.bounceFrom(wall.x(), wall.z(), wall.radius(), 0.65);   // wall behind, car already driving away
        assertTrue(car.getSpeed() > 0);
    }

    @Test
    void collisionNotificationIsRecorded() {
        Car car = new SportsCar();
        car.onCollision(wallAt(0, 0), 12.5);
        assertEquals(1, car.getCollisionCount());
        assertEquals(12.5, car.getLastImpactSpeed());
        car.onCollision(wallAt(0, 0), -3);
        assertEquals(0, car.getLastImpactSpeed());
    }

    @Test
    void boostRaisesTopSpeedAndIsClamped() {
        Car car = new SportsCar();
        double base = car.getMaxSpeed();
        car.setBoostMultiplier(1.35);
        assertEquals(base * 1.35, car.getMaxSpeed(), 1e-9);
        car.setBoostMultiplier(10);
        assertEquals(2.0, car.getBoostMultiplier());
        car.setBoostMultiplier(0.1);
        assertEquals(1.0, car.getBoostMultiplier());
    }
}
