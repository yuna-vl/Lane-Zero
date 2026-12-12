package com.lanezero.car;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * PERSON 2. Base class for everything that has a place in the world and is updated every frame.
 *
 * <p>Coordinate convention (shared with the JavaFX 3D scene): the world is the XZ plane,
 * +X is to the right, +Z is "forward" at heading 0, and the heading is in radians and grows
 * toward +X (so increasing heading = turning right). The forward vector is
 * {@code (sin(heading), cos(heading))}.</p>
 */
public abstract class GameObject {

    private static final AtomicInteger NEXT_ID = new AtomicInteger(1);

    private final int id = NEXT_ID.getAndIncrement();
    private double x;
    private double z;
    private double heading;

    public int getId() {
        return id;
    }

    public double getX() {
        return x;
    }

    public double getZ() {
        return z;
    }

    /** Heading in radians, normalised to [-PI, PI). */
    public double getHeading() {
        return heading;
    }

    public void setPosition(double x, double z) {
        this.x = x;
        this.z = z;
    }

    public void setHeading(double heading) {
        this.heading = normalizeAngle(heading);
    }

    /** Advance this object by {@code deltaSeconds}. */
    public abstract void update(double deltaSeconds);

    /** Wraps an angle into [-PI, PI). */
    public static double normalizeAngle(double angle) {
        double a = (angle + Math.PI) % (2 * Math.PI);
        if (a < 0) {
            a += 2 * Math.PI;
        }
        return a - Math.PI;
    }
}
