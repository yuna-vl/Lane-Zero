package com.lanezero.model;

/**
 * Configuration chosen before starting a race.
 * <p>DRAFT: team to confirm in week 3.</p>
 *
 * @param trackId      selected track identifier
 * @param carId        selected car identifier
 * @param mode         selected driving mode (e.g. Arcade, Simulation)
 * @param aiDifficulty selected AI difficulty level
 */
public record RaceConfig(
        String trackId,
        String carId,
        String mode,
        String aiDifficulty
) {
}
