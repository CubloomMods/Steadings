package com.steadings.features.resident.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CombatModeTest {
    @Test
    void nativeAllowsAnyTarget() {
        assertTrue(CombatMode.NATIVE.mayTarget(false, false));
    }

    @Test
    void passiveAllowsNoTargetNotEvenItsCurrentOneOrAnAttacker() {
        assertFalse(CombatMode.PASSIVE.mayTarget(true, false));
        assertFalse(CombatMode.PASSIVE.mayTarget(false, true));
    }

    @Test
    void defensiveAllowsOnlyTheCurrentTargetOrTheAttacker() {
        assertTrue(CombatMode.DEFENSIVE.mayTarget(true, false));
        assertTrue(CombatMode.DEFENSIVE.mayTarget(false, true));
        assertFalse(CombatMode.DEFENSIVE.mayTarget(false, false));
    }
}
