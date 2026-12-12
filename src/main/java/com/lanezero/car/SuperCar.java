package com.lanezero.car;

/**
 * PERSON 2. Highest top speed, strongest brakes and grip; demands precise driving.
 */
public class SuperCar extends Car {

    /** Stock stats. Must stay identical to the seed row in db/person2_schema.sql (checked by a test). */
    public static final CarStats DEFAULT_STATS = new CarStats(82.0, 29.0, 44.0, 2.5, 6.8, 1350.0);
    public static final String DEFAULT_NAME = "Vanta X1";

    public SuperCar() {
        this(DEFAULT_NAME, DEFAULT_STATS);
    }

    public SuperCar(String name, CarStats stats) {
        super(name, CarType.SUPER, stats);
    }
}
