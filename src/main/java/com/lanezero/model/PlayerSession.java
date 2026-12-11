package com.lanezero.model;

/**
 * Authenticated player session summary.
 * <p>DRAFT: team to confirm in week 3.</p>
 *
 * @param id      player database ID (0 or negative for guest)
 * @param name    player display username
 * @param credits current credit balance
 */
public record PlayerSession(
        int id,
        String name,
        int credits
) {
}
