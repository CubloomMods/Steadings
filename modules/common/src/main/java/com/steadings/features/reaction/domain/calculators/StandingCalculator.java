package com.steadings.features.reaction.domain.calculators;

import com.steadings.features.reaction.domain.entities.LimitsEntity;

/**
 * What one landmark thinks of one player: a whole number that starts at 0 and stays within its
 * bounds.
 */
public final class StandingCalculator {

    /** No instances: only static members. */
    private StandingCalculator() {}

    /** The standing after a change, kept within a landmark's limits. */
    public static int add(int standing, int amount, LimitsEntity limits) {
        return Math.max(limits.minStanding(), Math.min(limits.maxStanding(), standing + amount));
    }
}
