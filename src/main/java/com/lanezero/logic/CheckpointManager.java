package com.lanezero.logic;

/**
 * Tracks ordered checkpoint progression and completed laps for a car
 * using plain axis-aligned bounding boxes.
 */
public class CheckpointManager {

    private final int count;
    private final double[] xs;
    private final double[] ys;
    private final double[] ws;
    private final double[] hs;

    private int nextIndex;
    private int lapCount;
    private boolean passedLastCheckpoint;

    /**
     * Creates a checkpoint manager for {@code n} ordered checkpoints ({@code n >= 2}).
     *
     * @param n  number of checkpoints
     * @param xs x coordinates of each checkpoint box
     * @param ys y coordinates of each checkpoint box
     * @param ws widths of each checkpoint box
     * @param hs heights of each checkpoint box
     */
    public CheckpointManager(int n, double[] xs, double[] ys, double[] ws, double[] hs) {
        if (n < 2) {
            throw new IllegalArgumentException("Checkpoint count must be at least 2");
        }
        if (xs == null || ys == null || ws == null || hs == null) {
            throw new IllegalArgumentException("Checkpoint coordinate arrays must not be null");
        }
        if (xs.length != n || ys.length != n || ws.length != n || hs.length != n) {
            throw new IllegalArgumentException("Checkpoint array lengths must equal n");
        }

        this.count = n;
        this.xs = xs.clone();
        this.ys = ys.clone();
        this.ws = ws.clone();
        this.hs = hs.clone();
        this.nextIndex = 0;
        this.lapCount = 0;
        this.passedLastCheckpoint = false;
    }

    /**
     * Checks whether the car box overlaps the next expected checkpoint and
     * advances checkpoint or lap state by at most one step.
     *
     * @param x car x coordinate
     * @param y car y coordinate
     * @param w car width
     * @param h car height
     */
    public void update(double x, double y, double w, double h) {
        if (!CollisionManager.overlaps(
                x, y, w, h,
                xs[nextIndex], ys[nextIndex], ws[nextIndex], hs[nextIndex])) {
            return;
        }

        if (nextIndex == 0 && passedLastCheckpoint) {
            lapCount++;
            nextIndex = 1;
            passedLastCheckpoint = false;
            return;
        }

        if (nextIndex == count - 1) {
            nextIndex = 0;
            passedLastCheckpoint = true;
        } else {
            nextIndex++;
        }
    }

    public int getNextIndex() {
        return nextIndex;
    }

    public int getLapCount() {
        return lapCount;
    }
}
