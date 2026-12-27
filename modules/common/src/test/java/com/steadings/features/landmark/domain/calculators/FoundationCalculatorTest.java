package com.steadings.features.landmark.domain.calculators;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FoundationCalculatorTest {
    @Nested
    @DisplayName("Method depth() behaves correctly")
    class DepthMethod {
        @Test
        void depthIsZeroOnSolidGround() {
            assertEquals(OptionalInt.of(0), FoundationCalculator.depth(4, below -> false));
        }

        @Test
        void depthCountsTheOpenBlocksAboveTheFirstSolidOne() {
            assertEquals(OptionalInt.of(3), FoundationCalculator.depth(8, below -> below != 4));
        }

        @Test
        void depthFillsAGapAsDeepAsTheLimitAndNoDeeper() {
            assertEquals(OptionalInt.of(4), FoundationCalculator.depth(4, below -> below <= 4));
            assertEquals(OptionalInt.empty(), FoundationCalculator.depth(4, below -> below <= 5));
        }

        @Test
        void depthLooksDownwardsAndStopsAtTheFirstSolidBlock() {
            List<Integer> asked = new ArrayList<>();

            FoundationCalculator.depth(
                    8,
                    below -> {
                        asked.add(below);
                        return below < 3;
                    });

            assertEquals(List.of(1, 2, 3), asked);
        }
    }
}
