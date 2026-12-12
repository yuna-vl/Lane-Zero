package com.lanezero.car;

/**
 * PERSON 2. Balanced all-rounder: good grip, good brakes, forgiving to drive.
 */
public class SportsCar extends Car {

    /** Stock stats. Must stay identical to the seed row in db/person2_schema.sql (checked by a test). */
    public static final CarStats DEFAULT_STATS = new CarStats(68.0, 21.0, 36.0, 2.3, 5.5, 1250.0);
    public static final String DEFAULT_NAME = "Apex GT";

    public SportsCar() {
        this(DEFAULT_NAME, DEFAULT_STATS);
    }

    public SportsCar(String name, CarStats stats) {
        super(name, CarType.SPORTS, stats);
    }
}
