package com.lanezero.model;

/**
 * Strategy contract for driving mode rules (e.g. Arcade or Simulation).
 * <p>DRAFT: team to confirm in week 3.</p>
 */
public interface GameMode {

    /**
     * Returns the display name of this game mode.
     *
     * @return mode name
     */
    String getName();

    /**
     * Applies mode-specific handling rules for a single frame.
     *
     * @param currentState current vehicle state
     * @param command      control input for this frame
     * @param deltaTime    elapsed time in seconds
     * @return updated {@link CarState}
     */
    CarState applyRules(CarState currentState, InputCommand command, double deltaTime);
}
