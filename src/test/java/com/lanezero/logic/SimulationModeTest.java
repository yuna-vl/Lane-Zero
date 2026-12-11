package com.lanezero.logic;

import com.lanezero.model.CarState;
import com.lanezero.model.GameMode;
import com.lanezero.model.InputCommand;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SimulationModeTest {

    @Test
    void getNameReturnsSimulation() {
        GameMode mode = new SimulationMode();
        assertEquals("Simulation", mode.getName());
    }

    @Test
    void fuelDecreasesOverTimeAndNeverGoesBelowZero() {
        SimulationMode mode = new SimulationMode();
        CarState state = new CarState(0, 0, 0, 0, 20.0, false);
        InputCommand fullThrottle = new InputCommand(1.0, 0.0, 0.0, false);

        double initialFuel = mode.getFuel();
        mode.applyRules(state, fullThrottle, 1.0);
        assertTrue(mode.getFuel() < initialFuel);
        assertTrue(mode.getFuel() > 0.0);

        mode.applyRules(state, fullThrottle, 1000.0);
        assertEquals(0.0, mode.getFuel(), 0.0001);
    }

    @Test
    void wearIncreasesOverTimeAndIsCappedAtOne() {
        SimulationMode mode = new SimulationMode();
        CarState state = new CarState(0, 0, 0, 0, 50.0, false);
        InputCommand coasting = new InputCommand(0.0, 0.0, 0.0, false);

        mode.applyRules(state, coasting, 1.0);
        assertTrue(mode.getWear() > 0.0);
        assertTrue(mode.getWear() < SimulationMode.MAX_WEAR);

        mode.applyRules(state, coasting, 1000.0);
        assertEquals(SimulationMode.MAX_WEAR, mode.getWear(), 0.0001);
    }

    @Test
    void gripIsFullAtZeroWearAndMinimumAtFullWear() {
        SimulationMode mode = new SimulationMode();
        assertEquals(SimulationMode.FULL_GRIP, mode.getGrip(), 0.0001);

        CarState fastState = new CarState(0, 0, 0, 0, 100.0, false);
        InputCommand coasting = new InputCommand(0.0, 0.0, 0.0, false);
        mode.applyRules(fastState, coasting, 1000.0);

        assertEquals(SimulationMode.MAX_WEAR, mode.getWear(), 0.0001);
        assertEquals(SimulationMode.MIN_GRIP, mode.getGrip(), 0.0001);
    }

    @Test
    void zeroDeltaTimeChangesNothing() {
        SimulationMode mode = new SimulationMode();
        CarState state = new CarState(1, 2, 3, 45.0, 30.0, true);
        InputCommand fullThrottle = new InputCommand(1.0, 0.0, 0.5, false);

        double fuelBefore = mode.getFuel();
        double wearBefore = mode.getWear();
        double gripBefore = mode.getGrip();

        CarState result = mode.applyRules(state, fullThrottle, 0.0);

        assertEquals(fuelBefore, mode.getFuel(), 0.0001);
        assertEquals(wearBefore, mode.getWear(), 0.0001);
        assertEquals(gripBefore, mode.getGrip(), 0.0001);
        assertEquals(30.0, result.speed(), 0.0001);
    }

    @Test
    void applyRulesScalesSpeedByGripAndStopsCarWhenFuelIsEmpty() {
        SimulationMode mode = new SimulationMode();
        CarState state = new CarState(10, 0, 20, 90.0, 50.0, false);
        InputCommand throttle = new InputCommand(0.5, 0.0, 0.0, false);

        CarState afterOneSecond = mode.applyRules(state, throttle, 1.0);
        assertEquals(50.0 * mode.getGrip(), afterOneSecond.speed(), 0.0001);
        assertEquals(10.0, afterOneSecond.x(), 0.0001);
        assertEquals(20.0, afterOneSecond.z(), 0.0001);

        CarState afterFuelEmpty = mode.applyRules(state, throttle, 1000.0);
        assertEquals(0.0, mode.getFuel(), 0.0001);
        assertEquals(0.0, afterFuelEmpty.speed(), 0.0001);
        assertEquals(50.0, state.speed(), 0.0001);
    }
}
