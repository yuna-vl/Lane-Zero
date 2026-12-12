package com.lanezero.ui;

/**
 * Generates smooth fake race telemetry values for testing RaceHud without the 3D engine.
 */
public class FakeSnapshotGenerator {

    private static final int TOTAL_LAPS = 3;
    private static final int TOTAL_CARS = 6;
    private static final double LAP_DURATION_SECONDS = 14.0;

    private double elapsedSeconds;

    /**
     * Advances the simulated race clock by deltaSeconds and returns a fresh RaceSnapshot.
     */
    public RaceSnapshot nextSnapshot(double deltaSeconds) {
        if (deltaSeconds > 0) {
            elapsedSeconds += deltaSeconds;
        }

        // Oscillate speed between ~75 and ~245 km/h to simulate straights and corners.
        double speed = 160.0 + 85.0 * Math.sin(elapsedSeconds * 1.1) + 15.0 * Math.cos(elapsedSeconds * 2.7);
        speed = Math.max(0.0, speed);

        int lap = 1 + (int) ((elapsedSeconds / LAP_DURATION_SECONDS) % TOTAL_LAPS);

        // Shift position gently between 1st and 6th over the lap.
        int position = 1 + (int) Math.round(2.5 + 2.5 * Math.sin(elapsedSeconds * 0.45));
        position = Math.max(1, Math.min(TOTAL_CARS, position));

        // Drain nitro from 1.0 -> 0.0 over 7s, then refill 0.0 -> 1.0 over 7s.
        double cycle = (elapsedSeconds % 14.0) / 7.0;
        double nitro = cycle <= 1.0 ? (1.0 - cycle) : (cycle - 1.0);
        nitro = Math.max(0.0, Math.min(1.0, nitro));

        return new RaceSnapshot(speed, lap, TOTAL_LAPS, position, TOTAL_CARS, elapsedSeconds, nitro);
    }

    public RaceSnapshot initialSnapshot() {
        return new RaceSnapshot(0.0, 1, TOTAL_LAPS, TOTAL_CARS, TOTAL_CARS, 0.0, 1.0);
    }
}
