package com.lanezero.ai;

import com.lanezero.ai.AIModels.AICarState;
import com.lanezero.ai.AIModels.AICommand;
import com.lanezero.ai.AIModels.Waypoint;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for waypoint loading, steering direction, lap completion, difficulty speed ordering, and recovery.
 */
class AIControllerTest {

    @TempDir
    Path tempDir;

    @Test
    void loadWaypointsReadsCommaSeparatedCoordinates() throws IOException {
        Path file = tempDir.resolve("track.txt");
        Files.writeString(file, "# Oval sample\n10.5, 20.0\n\n-5.0, 12.5\n");

        List<Waypoint> waypoints = AIModels.loadWaypoints(file);

        assertEquals(2, waypoints.size());
        assertEquals(10.5, waypoints.get(0).x());
        assertEquals(20.0, waypoints.get(0).y());
        assertEquals(-5.0, waypoints.get(1).x());
        assertEquals(12.5, waypoints.get(1).y());
    }

    @Test
    void turnsLeftAndRightTowardTargetWaypoint() {
        List<Waypoint> leftTarget = List.of(new Waypoint(10.0, 10.0));
        AIController leftController = new AIController(leftTarget, Difficulty.HARD, 42L);
        AICommand leftCmd = leftController.update(new AICarState(0.0, 0.0, 0.0, 10.0), 0.05);
        assertTrue(leftCmd.steer() > 0.0, "Expected positive steer when target is to the left");

        List<Waypoint> rightTarget = List.of(new Waypoint(10.0, -10.0));
        AIController rightController = new AIController(rightTarget, Difficulty.HARD, 42L);
        AICommand rightCmd = rightController.update(new AICarState(0.0, 0.0, 0.0, 10.0), 0.05);
        assertTrue(rightCmd.steer() < 0.0, "Expected negative steer when target is to the right");
    }

    @Test
    void switchesWaypointsAndCompletesFullOvalLap() {
        List<Waypoint> oval = AISimulation.createOvalTrack();
        Waypoint start = oval.get(0);
        AIController controller = new AIController(oval, Difficulty.MEDIUM, 42L);
        AISimulation sim = new AISimulation(controller, new AICarState(start.x(), start.y(), Math.PI / 2.0, 0.0));

        boolean finished = sim.runOneLap(0.05, 2000);

        assertTrue(finished, "Car should complete one full lap around the oval track");
        assertTrue(controller.getLapsCompleted() >= 1);
    }

    @Test
    void hardDifficultyFinishesLapFasterThanEasy() {
        List<Waypoint> oval = AISimulation.createOvalTrack();
        Waypoint start = oval.get(0);

        AIController easyAi = new AIController(oval, Difficulty.EASY, 42L);
        AISimulation easySim = new AISimulation(easyAi, new AICarState(start.x(), start.y(), Math.PI / 2.0, 0.0));
        assertTrue(easySim.runOneLap(0.05, 2500));

        AIController hardAi = new AIController(oval, Difficulty.HARD, 42L);
        AISimulation hardSim = new AISimulation(hardAi, new AICarState(start.x(), start.y(), Math.PI / 2.0, 0.0));
        assertTrue(hardSim.runOneLap(0.05, 2500));

        assertTrue(hardSim.getElapsedTime() < easySim.getElapsedTime(),
                "HARD (" + hardSim.getElapsedTime() + "s) should finish faster than EASY ("
                        + easySim.getElapsedTime() + "s)");
    }

    @Test
    void recoversAfterBeingStuckAndContinuesToWaypoint() {
        List<Waypoint> target = List.of(new Waypoint(40.0, 0.0), new Waypoint(80.0, 0.0));
        AIController controller = new AIController(target, Difficulty.MEDIUM, 42L);

        // Simulate car facing the wrong way and stuck at speed 0 for 1.6 seconds.
        AICarState stuckCar = new AICarState(0.0, 0.0, Math.PI, 0.0);
        AICommand recoveryCmd = null;
        for (int i = 0; i < 16; i++) {
            recoveryCmd = controller.update(stuckCar, 0.1);
        }

        assertTrue(controller.isRecovering(), "AI should enter collision recovery after ~1.5s stopped");
        assertTrue(recoveryCmd.brake() > 0.0 && recoveryCmd.throttle() == 0.0,
                "Recovery should start by reversing");

        // Let the simulation drive out of recovery and reach the first waypoint.
        AISimulation sim = new AISimulation(controller, stuckCar);
        for (int i = 0; i < 400; i++) {
            sim.step(0.05);
            if (controller.getCurrentWaypointIndex() >= 1) {
                break;
            }
        }

        assertFalse(controller.isRecovering(), "Recovery should end once moving again");
        assertTrue(controller.getCurrentWaypointIndex() >= 1,
                "Car should reach the target waypoint after recovering");
    }
}
