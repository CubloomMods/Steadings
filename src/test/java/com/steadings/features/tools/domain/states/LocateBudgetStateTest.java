package com.steadings.features.tools.domain.states;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class LocateBudgetStateTest {
    @Nested
    @DisplayName("Method allows() behaves correctly")
    class AllowsMethod {
        @Test
        void allowsStepsUntilTheBudgetIsUsed() {
            LocateBudgetState budget = new LocateBudgetState();

            assertTrue(budget.allows(1, 100, 25));
            assertTrue(budget.allows(1, 124, 25));
            assertFalse(budget.allows(1, 125, 25));
        }

        @Test
        void allowsAgainInTheNextTick() {
            LocateBudgetState budget = new LocateBudgetState();
            budget.allows(1, 100, 25);

            assertTrue(budget.allows(2, 500, 25));
            assertFalse(budget.allows(2, 525, 25));
        }
    }
}
