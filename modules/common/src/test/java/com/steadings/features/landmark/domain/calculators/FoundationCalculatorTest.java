package com.steadings.features.landmark.domain.calculators;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FoundationCalculatorTest {
    @Nested
    @DisplayName("Method depth() behaves correctly")
    class DepthMethod {
        @Test
        void depthIsZeroOnSolidGround() {
            assertEquals(OptionalInt.of(0), FoundationCalculator.depth(4, 1, below -> false));
        }

        @Test
        void depthCountsTheOpenBlocksAboveTheFirstSolidOne() {
            assertEquals(OptionalInt.of(3), FoundationCalculator.depth(8, 1, below -> below != 4));
        }

        @Test
        void depthFillsAGapAsDeepAsTheLimitAndNoDeeper() {
            assertEquals(OptionalInt.of(4), FoundationCalculator.depth(4, 1, below -> below <= 4));
            assertEquals(
                    OptionalInt.empty(), FoundationCalculator.depth(4, 1, below -> below <= 5));
        }

        @Test
        void depthGoesThroughAShelfToTheTerrainsSurface() {
            // Solid 1 and 2 below the floor, air to 9, ground from 10.
            var depth = FoundationCalculator.depth(20, 10, below -> below > 2 && below < 10);

            assertEquals(OptionalInt.of(9), depth);
        }

        @Test
        void depthGoesOnThroughACaveBelowTheTerrainsSurface() {
            assertEquals(
                    OptionalInt.of(12), FoundationCalculator.depth(20, 5, below -> below <= 12));
        }

        @Test
        void depthIsEmptyWhenTheTerrainLiesBelowTheLimit() {
            assertEquals(OptionalInt.empty(), FoundationCalculator.depth(4, 9, below -> false));
        }

        @Test
        void depthTakesTerrainAboveTheFloorAsTheFloor() {
            assertEquals(OptionalInt.of(0), FoundationCalculator.depth(4, -6, below -> false));
        }

        @Test
        void depthLooksDownwardsAndStopsAtTheFirstSolidBlock() {
            List<Integer> asked = new ArrayList<>();

            FoundationCalculator.depth(
                    8,
                    1,
                    below -> {
                        asked.add(below);
                        return below < 3;
                    });

            assertEquals(List.of(1, 2, 3), asked);
        }
    }

    @Nested
    @DisplayName("Method soil() behaves correctly")
    class SoilMethod {
        @Test
        void soilEndsUnderTheThirdBlock() {
            assertTrue(FoundationCalculator.soil(1));
            assertTrue(FoundationCalculator.soil(3));
            assertFalse(FoundationCalculator.soil(4));
        }
    }

    @Nested
    @DisplayName("Method pick() behaves correctly")
    class PickMethod {
        @Test
        void pickIsTheSameEveryTimeAndWithinTheChoices() {
            var seen = new HashSet<Integer>();
            for (int x = -50; x < 50; x++) {
                int picked = FoundationCalculator.pick(7, x, -3, 2 * x, 3);
                assertEquals(picked, FoundationCalculator.pick(7, x, -3, 2 * x, 3));
                seen.add(picked);
            }

            assertEquals(Set.of(0, 1, 2), seen);
        }
    }
}
