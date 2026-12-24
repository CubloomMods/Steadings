package com.steadings.features.resident.domain;

/**
 * Whether what a player did to a resident counts as an attack. A hit that costs the resident
 * nothing does not.
 */
public final class AttackRule {
    private AttackRule() {}

    /**
     * @param healthLost the health the hit took
     * @param absorbed the absorption hearts it took
     * @param thorns the damage came back from the player's armor: the player struck nobody
     */
    public static boolean counts(float healthLost, float absorbed, boolean thorns) {
        return !thorns && (healthLost > 0 || absorbed > 0);
    }
}
