package com.steadings.features.resident.domain;

import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.Protection;
import java.util.Optional;
import java.util.Set;

/**
 * What a landmark changes about a resident's behaviour. NATIVE changes nothing.
 *
 * @param homeRadius how far from its marker the resident likes to stay
 * @param dropLoot false when its death drops neither items nor experience
 * @param manner how it stands and moves
 */
public record ResidentPolicy(
        CombatMode combat,
        Optional<Integer> homeRadius,
        Set<Protection> protectFrom,
        boolean dropLoot,
        Manner manner) {
    /** A policy with the usual way of standing and moving. */
    public ResidentPolicy(
            CombatMode combat,
            Optional<Integer> homeRadius,
            Set<Protection> protectFrom,
            boolean dropLoot) {
        this(combat, homeRadius, protectFrom, dropLoot, Manner.USUAL);
    }

    /** A policy that changes nothing about the mob. */
    public static final ResidentPolicy NATIVE =
            new ResidentPolicy(CombatMode.NATIVE, Optional.empty(), Set.of(), true);

    public ResidentPolicy {
        protectFrom = Set.copyOf(protectFrom);
    }
}
