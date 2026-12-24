package com.steadings.features.reaction.domain;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ConditionTest {
    @Nested
    @DisplayName("Method holds() behaves correctly")
    class HoldsMethod {
        @Test
        void holdsIsTrueOnlyWithinTheConditionsBounds() {
            Condition condition =
                    new Condition(Optional.of(-5), Optional.of(5), Optional.of(false));

            assertTrue(condition.holds(-5, false));
            assertTrue(condition.holds(5, false));
            assertTrue(
                    !condition.holds(6, false)
                            && !condition.holds(-6, false)
                            && !condition.holds(0, true));
        }
    }
}
