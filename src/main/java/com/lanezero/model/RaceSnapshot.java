package com.lanezero.model;

/**
 * Live race telemetry snapshot passed from race logic to the HUD.
 * <p>DRAFT: team to confirm in week 3.</p>
 *
 * @param speed     current speed
 * @param lap       current lap number (1-based)
 * @param totalLaps total laps in the race
 * @param position  current race position (1-based)
 * @param totalCars total number of cars in the race
 * @param elapsedMs elapsed race time in milliseconds
 * @param nitro     remaining nitro in [0.0, 1.0]
 */
public record RaceSnapshot(
        double speed,
        int lap,
        int totalLaps,
        int position,
        int totalCars,
        long elapsedMs,
        double nitro
) {
}
