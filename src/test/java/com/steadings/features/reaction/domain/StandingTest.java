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
        void addKeepsWithinALandmarksOwnRange() {
            var limits = new Limits(3, 2, 32, -5, 500);

            assertEquals(500, Standing.add(490, 200, limits));
            assertEquals(-5, Standing.add(0, -200, limits));
        }

        @Test
        void addKeepsStandingWithinItsBounds() {
            assertEquals(100, Standing.add(90, 200, Limits.USUAL));
            assertEquals(-100, Standing.add(-90, -200, Limits.USUAL));
            assertEquals(3, Standing.add(1, 2, Limits.USUAL));
        }
    }
}
