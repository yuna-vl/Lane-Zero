package com.lanezero.car;

import com.lanezero.model.CarState;
import com.lanezero.model.Collidable;
import com.lanezero.model.CollisionResult;
import com.lanezero.model.Drivable;
import com.lanezero.model.InputCommand;
import com.lanezero.model.Upgradeable;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CarInterfaceCompatibilityTest {

    private static final double DT = 1.0 / 60.0;

    @Test
    void drivableUpdateAdvancesPhysicsExactlyOncePerFrame() {
        Car viaCommand = new SportsCar();
        Car viaLegacy = new SportsCar();

        InputCommand cmd = new InputCommand(0.8, 0.0, 0.5, false);
        DriveInput legacy = new DriveInput(0.8, 0.0, 0.5, false);

        for (int i = 0; i < 60; i++) {
            viaCommand.update(cmd, DT);
            viaLegacy.applyInput(legacy, DT);
            viaLegacy.update(DT);
        }

        assertEquals(viaLegacy.getX(), viaCommand.getX(), 1e-12);
        assertEquals(viaLegacy.getZ(), viaCommand.getZ(), 1e-12);
        assertEquals(viaLegacy.getHeading(), viaCommand.getHeading(), 1e-12);
        assertEquals(viaLegacy.getSpeed(), viaCommand.getSpeed(), 1e-12);
    }

    @Test
    void drivableGetStateReturnsDegreesAndCurrentMotion() {
        Car car = new MuscleCar();
        car.placeAt(3.5, -7.25, Math.PI / 2);
        car.setSpeed(25.0);

        Drivable drivable = car;
        CarState state = drivable.getState();

        assertEquals(3.5, state.x(), 1e-9);
        assertEquals(0.0, state.y(), 1e-9);
        assertEquals(-7.25, state.z(), 1e-9);
        assertEquals(90.0, state.heading(), 1e-9);
        assertEquals(25.0, state.speed(), 1e-9);
        assertEquals(car.isDrifting(), state.drifting());
    }

    @Test
    void drivableUpdateHandlesNullAndNonPositiveDeltaTime() {
        Car car = new SportsCar();
        car.placeAt(1.0, 2.0, 0.0);
        car.setSpeed(10.0);

        car.update((InputCommand) null, 0.0);
        assertEquals(1.0, car.getX(), 1e-9);
        assertEquals(2.0, car.getZ(), 1e-9);
        assertEquals(10.0, car.getSpeed(), 1e-9);

        car.update((InputCommand) null, DT);
        assertTrue(car.getZ() > 2.0);
        assertTrue(car.getSpeed() < 10.0);
    }

    @Test
    void upgradeableIncrementsByOneUpToMaxAndRejectsInvalidTypes() {
        Upgradeable upgradeable = new SuperCar();

        for (int expected = 1; expected <= UpgradeType.MAX_LEVEL; expected++) {
            assertTrue(upgradeable.applyUpgrade("engine"));
            assertEquals(expected, upgradeable.getUpgradeLevel("ENGINE"));
        }
        assertFalse(upgradeable.applyUpgrade("ENGINE"));
        assertEquals(UpgradeType.MAX_LEVEL, upgradeable.getUpgradeLevel("engine"));

        assertFalse(upgradeable.applyUpgrade("turbo"));
        assertFalse(upgradeable.applyUpgrade("   "));
        assertFalse(upgradeable.applyUpgrade((String) null));
    }

    @Test
    void collidableDetectsCarOverlapAndAppliesSpeedLossFactor() {
        Car a = new SportsCar();
        Car b = new SportsCar();
        a.placeAt(0.0, 0.0, 0.0);
        a.setSpeed(40.0);
        b.placeAt(0.0, 1.5, 0.0);

        CollisionResult result = a.checkCollision(b);
        assertTrue(result.collided());
        assertEquals(Car.DEFAULT_COLLISION_SPEED_LOSS, result.speedLossFactor(), 1e-9);

        a.onCollision(result);
        assertEquals(1, a.getCollisionCount());
        assertEquals(40.0, a.getLastImpactSpeed(), 1e-9);
        double dist = Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
        assertTrue(dist >= a.getRadius() + b.getRadius() - 1e-9);
        assertTrue(a.getSpeed() <= 0.0);
    }

    @Test
    void collidableOnCollisionInterpretsSpeedLossFactorAsFractionLost() {
        Car car = new SportsCar();
        car.placeAt(0.0, 0.0, 0.0);
        car.setSpeed(20.0);

        car.onCollision(new CollisionResult(true, 0.0, 0.0, 0.25));
        assertEquals(15.0, car.getSpeed(), 1e-9);
        assertEquals(1, car.getCollisionCount());
        assertEquals(20.0, car.getLastImpactSpeed(), 1e-9);

        car.onCollision(new CollisionResult(false, 5.0, 5.0, 0.5));
        assertEquals(15.0, car.getSpeed(), 1e-9);
        assertEquals(1, car.getCollisionCount());
    }

    @Test
    void collidableDoesNotAssumeNonCarIsACar() {
        Car car = new SportsCar();
        Collidable nonCar = new Collidable() {
            @Override
            public CollisionResult checkCollision(Collidable other) {
                return new CollisionResult(false, 0, 0, 0);
            }

            @Override
            public void onCollision(CollisionResult result) {
            }
        };

        CollisionResult result = car.checkCollision(nonCar);
        assertFalse(result.collided());
        assertFalse(car.checkCollision(car).collided());
        assertFalse(car.checkCollision(null).collided());
    }
}
