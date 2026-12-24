package com.steadings.core.constants;

/**
 * Which targets a resident's own AI may pick. It never adds AI: it only refuses some of what the
 * mob would have chosen.
 */
public enum CombatMode {
    /** The mob picks its targets as it always does. */
    NATIVE,

    /** The mob never picks a target. */
    PASSIVE,

    /** The mob only goes after whoever just hurt it. */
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
