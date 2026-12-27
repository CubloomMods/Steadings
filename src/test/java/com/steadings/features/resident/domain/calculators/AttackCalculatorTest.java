package com.steadings.features.resident.domain.calculators;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AttackCalculatorTest {

    @Nested
    @DisplayName("Method counts() behaves correctly")
    class CountsMethod {
        @Test
        void countsAcceptsALossOfHealthOrAbsorption() {
            assertTrue(AttackCalculator.counts(1, 0, false));
            assertTrue(AttackCalculator.counts(0, 1, false));
        }

        @Test
        void countsRefusesAHitThatCostsNothing() {
            assertFalse(AttackCalculator.counts(0, 0, false));
        }

        @Test
        void countsRefusesThorns() {
            assertFalse(AttackCalculator.counts(1, 1, true));
        }
    }
}
