package com.steadings.core.constants;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.LandmarkEventKind;
import com.steadings.core.constants.Enums.Protection;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EnumsTest {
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

    @Nested
    @DisplayName("Method against() behaves correctly")
    class AgainstMethod {
        @Test
        void againstTellsDamageApartByWhoIsResponsible() {
            assertEquals(Optional.of(Protection.PLAYERS), Protection.against(true, false, true));
            assertEquals(Optional.of(Protection.PLAYERS), Protection.against(true, true, true));
            assertEquals(
                    Optional.of(Protection.HOSTILE_MOBS), Protection.against(false, true, true));
            assertEquals(
                    Optional.of(Protection.ENVIRONMENT), Protection.against(false, false, false));
        }

        @Test
        void againstGivesNothingForANeutralMob() {
            assertEquals(Optional.empty(), Protection.against(false, false, true));
        }
    }

    @Nested
    @DisplayName("Method durable() behaves correctly")
    class DurableMethod {
        @Test
        void durableIsTrueOnlyForLastingChanges() {
            assertTrue(LandmarkEventKind.DIED.durable());
            assertTrue(LandmarkEventKind.DESTROYED.durable());
            assertFalse(LandmarkEventKind.ATTACKED.durable());
        }
    }
}
