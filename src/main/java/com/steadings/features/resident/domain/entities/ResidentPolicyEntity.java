package com.steadings.features.resident.domain.entities;

import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.Protection;
import java.util.Optional;
import java.util.Set;

/** What a landmark changes about a resident's behaviour. NATIVE changes nothing. */
public record ResidentPolicyEntity(
        CombatMode combat,
        /** How far from its position the resident likes to stay. */
        Optional<Integer> homeRadius,
        Set<Protection> protectFrom,
        /** False when its death drops neither items nor experience. */
        boolean dropLoot,
        /** How it stands and moves. */
        MannerEntity manner) {
    /** A policy that changes nothing about the mob. */
    public static final ResidentPolicyEntity NATIVE =
            new ResidentPolicyEntity(
                    CombatMode.NATIVE, Optional.empty(), Set.of(), true, MannerEntity.USUAL);

    public ResidentPolicyEntity {
        protectFrom = Set.copyOf(protectFrom);
    }
}
