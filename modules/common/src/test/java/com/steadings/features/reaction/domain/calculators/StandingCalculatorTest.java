package com.steadings.features.reaction.domain.calculators;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.steadings.features.reaction.domain.entities.LimitsEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class StandingCalculatorTest {
    @Nested
    @DisplayName("Method add() behaves correctly")
    class AddMethod {
        @Test
        void addKeepsWithinALandmarksOwnRange() {
            var limits = new LimitsEntity(3, 2, 32, -5, 500);

            assertEquals(500, StandingCalculator.add(490, 200, limits));
            assertEquals(-5, StandingCalculator.add(0, -200, limits));
        }

        @Test
        void addKeepsStandingWithinItsBounds() {
            assertEquals(100, StandingCalculator.add(90, 200, LimitsEntity.USUAL));
            assertEquals(-100, StandingCalculator.add(-90, -200, LimitsEntity.USUAL));
            assertEquals(3, StandingCalculator.add(1, 2, LimitsEntity.USUAL));
        }
    }
}
