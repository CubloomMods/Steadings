package com.steadings.features.tools.domain.calculators;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SearchRadiusCalculatorTest {
    @Nested
    @DisplayName("Method rings() behaves correctly")
    class RingsMethod {
        @Test
        void ringsCoversTheRadiusAndOneCellMore() {
            assertEquals(21, SearchRadiusCalculator.rings(10_000, 32, 100));
            assertEquals(2, SearchRadiusCalculator.rings(512, 32, 100));
            assertEquals(3, SearchRadiusCalculator.rings(513, 32, 100));
        }

        @Test
        void ringsNeverGoesPastTheLimit() {
            assertEquals(100, SearchRadiusCalculator.rings(10_000_000, 1, 100));
        }
    }

    @Nested
    @DisplayName("Method within() behaves correctly")
    class WithinMethod {
        @Test
        void withinCountsTheEdgeAndNothingFurther() {
            assertTrue(SearchRadiusCalculator.within(5, 0, 0, 3, 4));
            assertTrue(SearchRadiusCalculator.within(5, 10, 10, 7, 6));
            assertFalse(SearchRadiusCalculator.within(5, 0, 0, 3, 5));
        }

        @Test
        void withinDoesNotOverflowAcrossTheWorld() {
            assertFalse(SearchRadiusCalculator.within(1000, -30_000_000, 0, 30_000_000, 0));
        }
    }
}
