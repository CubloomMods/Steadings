package com.steadings.features.reaction.domain;

/**
 * What one landmark thinks of one player: a whole number that starts at 0 and stays within its
 * bounds.
 */
public final class Standing {
    public static final int MIN = -100;
    public static final int MAX = 100;

    private Standing() {}

    public static int add(int standing, int amount) {
        return Math.max(MIN, Math.min(MAX, standing + amount));
    }
}
