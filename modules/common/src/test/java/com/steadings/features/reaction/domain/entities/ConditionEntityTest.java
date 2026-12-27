package com.steadings.features.reaction.domain.entities;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ConditionEntityTest {
    @Nested
    @DisplayName("Method holds() behaves correctly")
    class HoldsMethod {
        @Test
        void holdsIsTrueOnlyWithinTheConditionsBounds() {
            ConditionEntity condition =
                    new ConditionEntity(Optional.of(-5), Optional.of(5), Optional.of(false));

            assertTrue(condition.holds(-5, false));
            assertTrue(condition.holds(5, false));
            assertTrue(
                    !condition.holds(6, false)
                            && !condition.holds(-6, false)
                            && !condition.holds(0, true));
        }
    }
}
