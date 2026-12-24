package com.steadings.features.resident.domain;

/**
 * Which targets a resident's own AI may pick. It never adds AI: it only refuses some of what the
 * mob would have chosen.
 */
public enum CombatMode {
    NATIVE,
    PASSIVE,
    DEFENSIVE;

    /**
     * @param current the candidate is already the target
     * @param attacker the candidate is who last hurt the resident
     */
    public boolean mayTarget(boolean current, boolean attacker) {
        return switch (this) {
            case NATIVE -> true;
            case PASSIVE -> false;
            case DEFENSIVE -> current || attacker;
        };
    }
}
