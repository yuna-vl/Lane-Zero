package com.lanezero.ai;

import com.lanezero.ai.AIModels.AICarState;
import com.lanezero.ai.AIModels.Waypoint;

import java.util.List;

/**
 * Console demo that drives an AI car around one lap of an oval track.
 */
public class AIDemo {

    public static void main(String[] args) {
        List<Waypoint> ovalTrack = AISimulation.createOvalTrack();
        Waypoint start = ovalTrack.get(0);
        AICarState initialState = new AICarState(start.x(), start.y(), Math.PI / 2.0, 0.0);

        AIController controller = new AIController(ovalTrack, Difficulty.MEDIUM, 42L);
        AISimulation simulation = new AISimulation(controller, initialState);

        double dt = 0.05;
        int step = 0;
        while (controller.getLapsCompleted() < 1 && step < 2000) {
            simulation.step(dt);
            if (step % 20 == 0) {
                AICarState car = simulation.getCarState();
                System.out.printf("t=%5.2fs | wp=%2d | pos=(%6.1f, %6.1f) | speed=%5.1f%n",
                        simulation.getElapsedTime(),
                        controller.getCurrentWaypointIndex(),
                        car.x(), car.y(), car.speed());
            }
            step++;
        }

        System.out.printf("Lap completed: %s in %.2f seconds (%d steps)%n",
                controller.getLapsCompleted() >= 1, simulation.getElapsedTime(), step);
    }
}
