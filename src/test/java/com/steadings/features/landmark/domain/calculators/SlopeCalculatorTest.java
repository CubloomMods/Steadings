package com.steadings.features.landmark.domain.calculators;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.features.landmark.domain.entities.FootprintEntity;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SlopeCalculatorTest {
    @Nested
    @DisplayName("Method distance() behaves correctly")
    class DistanceMethod {
        private final FootprintEntity footprint = new FootprintEntity(0, 0, 9, 9);

        @Test
        void distanceIsZeroInsideAndCountsStraightOut() {
            assertEquals(0, SlopeCalculator.distance(footprint, 0, 9));
            assertEquals(1, SlopeCalculator.distance(footprint, -1, 5));
            assertEquals(3, SlopeCalculator.distance(footprint, 5, 12));
        }

        @Test
        void distanceRoundsTheCorners() {
            assertEquals(5, SlopeCalculator.distance(footprint, 12, 13));
            assertEquals(5, SlopeCalculator.distance(footprint, -3, -3));
        }
    }

    @Nested
    @DisplayName("Method ceiling() behaves correctly")
    class CeilingMethod {
        @Test
        void ceilingIsTheFloorBesideTheWallsAndRisesTwoABlockFurtherOut() {
            assertEquals(64, SlopeCalculator.ceiling(64, 1, 2));
            assertEquals(66, SlopeCalculator.ceiling(64, 2, 0));
            assertEquals(87, SlopeCalculator.ceiling(64, 12, 1));
        }
    }

    @Nested
    @DisplayName("Method support() behaves correctly")
    class SupportMethod {
        @Test
        void supportHoldsTheLedgeAndThenFallsAway() {
            assertEquals(80, SlopeCalculator.support(80, 0));
            assertEquals(80, SlopeCalculator.support(80, 3));
            assertEquals(78, SlopeCalculator.support(80, 4));
        }
    }

    @Nested
    @DisplayName("Method keeps() behaves correctly")
    class KeepsMethod {
        private final FootprintEntity other = new FootprintEntity(0, 0, 9, 9);

        @Test
        void keepsAColumnUnderABuildingThatRisesAboveTheNewGround() {
            assertTrue(SlopeCalculator.keeps(other, 70, 0, 9, 69));
        }

        @Test
        void keepsNothingUnderABuildingThatEndsAtOrBelowTheNewGround() {
            assertFalse(SlopeCalculator.keeps(other, 70, 5, 5, 70));
            assertFalse(SlopeCalculator.keeps(other, 20, 5, 5, 70));
        }

        @Test
        void keepsNothingBesideTheBuilding() {
            assertFalse(SlopeCalculator.keeps(other, 70, 10, 5, 60));
            assertFalse(SlopeCalculator.keeps(other, 70, 10, 10, 60));
        }

        @Test
        void keepsEveryCornerOfTheBuilding() {
            assertTrue(SlopeCalculator.keeps(other, 70, 0, 0, 60));
            assertTrue(SlopeCalculator.keeps(other, 70, 9, 9, 60));
        }
    }

    @Nested
    @DisplayName("Method wobble() behaves correctly")
    class WobbleMethod {
        @Test
        void wobbleStaysInItsRangeAndUsesAllOfIt() {
            Set<Integer> seen = new HashSet<>();
            for (int x = -200; x < 200; x++) {
                for (int z = -50; z < 50; z++) seen.add(SlopeCalculator.wobble(7, x, z));
            }

            assertEquals(Set.of(-1, 0, 1, 2), seen);
        }

        @Test
        void wobbleIsTheSameForASeedAndColumnAndDiffersBetweenSeeds() {
            boolean differs = false;
            for (int x = 0; x < 64; x++) {
                assertEquals(SlopeCalculator.wobble(1, x, -x), SlopeCalculator.wobble(1, x, -x));
                differs |= SlopeCalculator.wobble(1, x, 0) != SlopeCalculator.wobble(2, x, 0);
            }

            assertTrue(differs);
        }
    }
}
