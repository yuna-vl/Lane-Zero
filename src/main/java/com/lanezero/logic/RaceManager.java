package com.lanezero.logic;

/**
 * Tracks lap progress and finish order for multiple cars in a race.
 */
public class RaceManager {

    private final int requiredLaps;
    private final CheckpointManager[] checkpointManagers;
    private final int[] positions;
    private int finishedCount;

    /**
     * Creates a race manager with one {@link CheckpointManager} per car.
     *
     * @param cars            number of cars ({@code >= 1})
     * @param requiredLaps    laps required to finish ({@code >= 1})
     * @param checkpointCount number of checkpoints on the track ({@code >= 2})
     * @param xs              checkpoint x coordinates
     * @param ys              checkpoint y coordinates
     * @param ws              checkpoint widths
     * @param hs              checkpoint heights
     */
    public RaceManager(int cars, int requiredLaps, int checkpointCount,
            double[] xs, double[] ys, double[] ws, double[] hs) {
        if (cars < 1) {
            throw new IllegalArgumentException("Car count must be at least 1");
        }
        if (requiredLaps < 1) {
            throw new IllegalArgumentException("Required laps must be at least 1");
        }

        this.requiredLaps = requiredLaps;
        this.checkpointManagers = new CheckpointManager[cars];
        for (int i = 0; i < cars; i++) {
            this.checkpointManagers[i] = new CheckpointManager(checkpointCount, xs, ys, ws, hs);
        }
        this.positions = new int[cars];
        this.finishedCount = 0;
    }

    /**
     * Convenience constructor deriving the checkpoint count from {@code xs.length}.
     */
    public RaceManager(int cars, int requiredLaps,
            double[] xs, double[] ys, double[] ws, double[] hs) {
        this(cars, requiredLaps, xs == null ? 0 : xs.length, xs, ys, ws, hs);
    }

    /**
     * Forwards the car's current bounding box to its {@link CheckpointManager}
     * unless the car has already finished the race.
     */
    public void update(int car, double x, double y, double w, double h) {
        validateCarIndex(car);
        if (positions[car] != 0) {
            return;
        }

        CheckpointManager manager = checkpointManagers[car];
        manager.update(x, y, w, h);
        if (manager.getLapCount() >= requiredLaps) {
            finishedCount++;
            positions[car] = finishedCount;
        }
    }

    /**
     * Returns the finish position (1-based) for {@code car}, or {@code 0} if not finished.
     */
    public int getPosition(int car) {
        validateCarIndex(car);
        return positions[car];
    }

    /**
     * Returns {@code true} once every car has finished the race.
     */
    public boolean isRaceOver() {
        return finishedCount == checkpointManagers.length;
    }

    private void validateCarIndex(int car) {
        if (car < 0 || car >= checkpointManagers.length) {
            throw new IllegalArgumentException("Car index out of range: " + car);
        }
    }
}
