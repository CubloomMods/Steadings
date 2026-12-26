package com.steadings.features.resident.domain;

/**
 * Whether what a player did to a resident counts as an attack. A hit that costs the resident
 * nothing does not.
 */
public final class AttackRule {
    /** No instances: only static members. */
    private AttackRule() {}

    /**
     * Whether a hit hurt the resident enough, from a player and not by their thorns, to count as an
     * attack.
     */
    public static boolean counts(float healthLost, float absorbed, boolean thorns) {
        return !thorns && (healthLost > 0 || absorbed > 0);
    }
}
