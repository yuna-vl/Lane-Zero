package com.lanezero.logic;

public class CollisionManager {

    private static final double BOUNCE_DAMPING_FACTOR = 0.8;

    public static boolean overlaps(double x1, double y1, double w1, double h1,
            double x2, double y2, double w2, double h2) {
        return x1 < x2 + w2 && x1 + w1 > x2
                && y1 < y2 + h2 && y1 + h1 > y2;
    }

    /**
     * Pushes box A away from box B along the axis with the smaller overlap
     * and returns the updated {@code {newAx, newAy}} position.
     */
    public static double[] bounce(double ax, double ay, double aw, double ah,
            double bx, double by, double bw, double bh) {
        if (!overlaps(ax, ay, aw, ah, bx, by, bw, bh)) {
            return new double[] { ax, ay };
        }

        double overlapX = Math.min(ax + aw, bx + bw) - Math.max(ax, bx);
        double overlapY = Math.min(ay + ah, by + bh) - Math.max(ay, by);

        if (overlapX <= overlapY) {
            double centerAx = ax + aw / 2.0;
            double centerBx = bx + bw / 2.0;
            double newAx = centerAx < centerBx ? ax - overlapX : ax + overlapX;
            return new double[] { newAx, ay };
        }

        double centerAy = ay + ah / 2.0;
        double centerBy = by + bh / 2.0;
        double newAy = centerAy < centerBy ? ay - overlapY : ay + overlapY;
        return new double[] { ax, newAy };
    }

    /**
     * Returns reduced post-collision speeds {@code {speedA, speedB}} after an impact.
     */
    public static double[] bounceSpeeds(double speedA, double speedB) {
        return new double[] {
                speedA * BOUNCE_DAMPING_FACTOR,
                speedB * BOUNCE_DAMPING_FACTOR
        };
    }
}