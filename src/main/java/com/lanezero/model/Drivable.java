package com.lanezero.model;

/**
 * Contract for any vehicle that can be driven by player or AI input.
 * <p>DRAFT: team to confirm in week 3.</p>
 */
public interface Drivable {

    /**
     * Advances vehicle movement for one frame.
     *
     * @param command   control inputs for this frame
     * @param deltaTime elapsed time in seconds since the previous frame
     */
    void update(InputCommand command, double deltaTime);

    /**
     * Returns the current physical state of the vehicle.
     *
     * @return current {@link CarState}
     */
    CarState getState();
}
