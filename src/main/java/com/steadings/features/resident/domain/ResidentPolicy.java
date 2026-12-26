package com.steadings.features.resident.domain;

import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.Protection;
import java.util.Optional;
import java.util.Set;

/** What a landmark changes about a resident's behaviour. NATIVE changes nothing. */
public record ResidentPolicy(
        CombatMode combat,
        /** How far from its position the resident likes to stay. */
        Optional<Integer> homeRadius,
        Set<Protection> protectFrom,
        /** False when its death drops neither items nor experience. */
        boolean dropLoot,
        /** How it stands and moves. */
        Manner manner) {
    /** A policy that changes nothing about the mob. */
    public static final ResidentPolicy NATIVE =
            new ResidentPolicy(CombatMode.NATIVE, Optional.empty(), Set.of(), true, Manner.USUAL);

    public ResidentPolicy {
        protectFrom = Set.copyOf(protectFrom);
    }
}
