package com.lanezero.car.service;

/** PERSON 2. Outcome of a garage action; {@code message} is safe to show to the player. */
public record GarageResult(boolean success, String message) {

    public static GarageResult ok(String message) {
        return new GarageResult(true, message);
    }

    public static GarageResult fail(String message) {
        return new GarageResult(false, message);
    }
}
