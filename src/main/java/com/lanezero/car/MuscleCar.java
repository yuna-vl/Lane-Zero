package com.lanezero.car;

/**
 * PERSON 2. Brutal acceleration, heavy and loose: low grip means it drifts (and fills the nitro) easily.
 */
public class MuscleCar extends Car {

    /** Stock stats. Must stay identical to the seed row in db/person2_schema.sql (checked by a test). */
    public static final CarStats DEFAULT_STATS = new CarStats(64.0, 27.0, 30.0, 1.9, 3.6, 1700.0);
    public static final String DEFAULT_NAME = "Brutus V8";

    public MuscleCar() {
        this(DEFAULT_NAME, DEFAULT_STATS);
    }

    public MuscleCar(String name, CarStats stats) {
        super(name, CarType.MUSCLE, stats);
    }
}
