package com.steadings.features.resident.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AttackRuleTest {
    @Test
    void losingHealthOrAbsorptionIsAnAttack() {
        assertTrue(AttackRule.counts(1, 0, false));
        assertTrue(AttackRule.counts(0, 1, false));
    }

    @Test
    void aHitThatCostsNothingIsNotAnAttack() {
        assertFalse(AttackRule.counts(0, 0, false));
    }

    @Test
    void thornsAreNotAnAttack() {
        assertFalse(AttackRule.counts(1, 1, true));
    }
}
