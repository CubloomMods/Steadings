package com.steadings.features.reaction.domain;

import static com.steadings.core.constants.ReactionConstants.MAX_STANDING;
import static com.steadings.core.constants.ReactionConstants.MIN_STANDING;

/**
 * What one landmark thinks of one player: a whole number that starts at 0 and stays within its
 * bounds.
 */
public final class Standing {

    private Standing() {}

    /** The standing after a change, kept within its limits. */
    public static int add(int standing, int amount) {
        return Math.max(MIN_STANDING, Math.min(MAX_STANDING, standing + amount));
    }
}
