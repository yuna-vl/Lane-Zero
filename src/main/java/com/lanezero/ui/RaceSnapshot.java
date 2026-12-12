package com.lanezero.ui;

// TEMP: replace later with com.lanezero.model.RaceSnapshot once teammates confirm fields

/**
 * Temporary race state snapshot used by RaceHud until race telemetry is connected.
 */
public record RaceSnapshot(
        double speed,
        int lap,
        int totalLaps,
        int position,
        int totalCars,
        double timeSeconds,
        double nitro
) {
}
