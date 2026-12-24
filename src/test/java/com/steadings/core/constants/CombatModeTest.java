package com.steadings.core.constants;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.core.constants.Enums.CombatMode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CombatModeTest {

    @Nested
    @DisplayName("Method mayTarget() behaves correctly")
    class MayTargetMethod {
        @Test
        void mayTargetAllowsAnyTargetWhenNative() {
            assertTrue(CombatMode.NATIVE.mayTarget(false, false));
        }

        @Test
        void mayTargetAllowsNothingWhenPassive() {
            assertFalse(CombatMode.PASSIVE.mayTarget(true, false));
            assertFalse(CombatMode.PASSIVE.mayTarget(false, true));
        }

        @Test
        void mayTargetAllowsOnlyTheCurrentTargetOrAttackerWhenDefensive() {
            assertTrue(CombatMode.DEFENSIVE.mayTarget(true, false));
            assertTrue(CombatMode.DEFENSIVE.mayTarget(false, true));
            assertFalse(CombatMode.DEFENSIVE.mayTarget(false, false));
        }
    }
}
