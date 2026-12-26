package com.steadings.features.reaction.domain;

/**
 * What one landmark thinks of one player: a whole number that starts at 0 and stays within its
 * bounds.
 */
public final class Standing {

    private Standing() {}

    /** The standing after a change, kept within its limits. */
    public static int add(int standing, int amount) {
        return add(standing, amount, Limits.USUAL);
    }

    /** The standing after a change, kept within a landmark's limits. */
    public static int add(int standing, int amount, Limits limits) {
        return Math.max(limits.minStanding(), Math.min(limits.maxStanding(), standing + amount));
    }
}
