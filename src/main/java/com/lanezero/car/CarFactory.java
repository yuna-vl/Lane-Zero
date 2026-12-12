package com.lanezero.car;

import java.util.Map;

/**
 * PERSON 2. Creates concrete cars. Person 4's AIController / race setup can use
 * {@link #create(CarType)} for stock AI opponents; the GarageService uses
 * {@link #create(CarType, String, CarStats)} for the player's database-backed car.
 */
public final class CarFactory {

    private CarFactory() {
    }

    /** Stock car of the given class (default name and stats). */
    public static Car create(CarType type) {
        return switch (type) {
            case SPORTS -> new SportsCar();
            case MUSCLE -> new MuscleCar();
            case SUPER -> new SuperCar();
        };
    }

    public static Car create(CarType type, String name, CarStats stats) {
        return switch (type) {
            case SPORTS -> new SportsCar(name, stats);
            case MUSCLE -> new MuscleCar(name, stats);
            case SUPER -> new SuperCar(name, stats);
        };
    }

    /** Car with the given upgrade levels already applied. */
    public static Car create(CarType type, String name, CarStats stats, Map<UpgradeType, Integer> upgrades) {
        Car car = create(type, name, stats);
        upgrades.forEach(car::applyUpgrade);
        return car;
    }

    /** Stock stats of a class, for catalogue displays and tests. */
    public static CarStats defaultStats(CarType type) {
        return switch (type) {
            case SPORTS -> SportsCar.DEFAULT_STATS;
            case MUSCLE -> MuscleCar.DEFAULT_STATS;
            case SUPER -> SuperCar.DEFAULT_STATS;
        };
    }
}
