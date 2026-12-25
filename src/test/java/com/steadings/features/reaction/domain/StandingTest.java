package com.steadings.features.reaction.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class StandingTest {
    @Nested
    @DisplayName("Method add() behaves correctly")
    class AddMethod {
        @Test
        void addKeepsStandingWithinItsBounds() {
            assertEquals(100, Standing.add(90, 200));
            assertEquals(-100, Standing.add(-90, -200));
            assertEquals(3, Standing.add(1, 2));
        }
    }
}
