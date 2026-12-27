package com.steadings.features.landmark.generation.domain.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntBinaryOperator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FootprintEntityTest {

    @Nested
    @DisplayName("Method centred() behaves correctly")
    class CentredMethod {
        @Test
        void centredCentresTheFootprintAndTurnsItWithTheTemplate() {
            assertEquals(
                    new FootprintEntity(-5, -2, 4, 1), FootprintEntity.centred(0, 0, 10, 4, 0));
            assertEquals(
                    new FootprintEntity(-5, -2, 4, 1), FootprintEntity.centred(0, 0, 10, 4, 2));
            assertEquals(
                    new FootprintEntity(-2, -5, 1, 4), FootprintEntity.centred(0, 0, 10, 4, 1));
            assertEquals(
                    new FootprintEntity(-2, -5, 1, 4), FootprintEntity.centred(0, 0, 10, 4, 3));
        }
    }

    @Nested
    @DisplayName("Method level() behaves correctly")
    class LevelMethod {
        @Test
        void levelAcceptsFlatGroundAndGentleSlopes() {
            FootprintEntity footprint = FootprintEntity.centred(8, 8, 17, 17, 0);

            assertTrue(footprint.level(0, (x, z) -> 64));
            assertTrue(footprint.level(4, (x, z) -> 64 + x / 4));
            assertFalse(footprint.level(3, (x, z) -> 64 + x / 4));
        }

        @Test
        void levelSeesACliffUnderAnyEdge() {
            FootprintEntity footprint = new FootprintEntity(0, 0, 47, 47);

            assertFalse(footprint.level(8, (x, z) -> x == 47 ? 20 : 64));
            assertFalse(footprint.level(8, (x, z) -> z == 0 ? 20 : 64));
            assertFalse(footprint.level(8, (x, z) -> x == 0 && z == 47 ? 90 : 64));
        }

        @Test
        void levelSamplesOnlyTheTurnedFootprint() {
            // A ridge along x beyond the long side of a building that runs along z.
            IntBinaryOperator ridge = (x, z) -> Math.abs(x) > 6 ? 90 : 64;

            assertFalse(FootprintEntity.centred(0, 0, 32, 8, 0).level(4, ridge));
            assertTrue(FootprintEntity.centred(0, 0, 32, 8, 1).level(4, ridge));
        }

        @Test
        void levelTakesABoundedNumberOfSamplesThatCoverTheCorners() {
            List<String> sampled = new ArrayList<>();
            new FootprintEntity(0, 0, 127, 2)
                    .level(
                            0,
                            (x, z) -> {
                                sampled.add(x + "," + z);
                                return 0;
                            });

            assertEquals(10, sampled.size());
            assertTrue(sampled.containsAll(List.of("0,0", "127,0", "0,2", "127,2")));
        }

        @Test
        void levelTakesOneSampleForOneBlockAndStopsAtTheAnswer() {
            List<Integer> sampled = new ArrayList<>();
            new FootprintEntity(3, 3, 3, 3).level(0, (x, z) -> sampled.add(x) ? 0 : 1);
            assertEquals(1, sampled.size());

            sampled.clear();
            new FootprintEntity(0, 0, 47, 47)
                    .level(
                            0,
                            (x, z) -> {
                                sampled.add(x);
                                return sampled.size();
                            });
            assertEquals(2, sampled.size());
        }
    }

    @Nested
    @DisplayName("Method dry() behaves correctly")
    class DryMethod {
        @Test
        void dryIsFalseWhenOneSampledColumnHasFluidAboveItsGround() {
            FootprintEntity footprint = FootprintEntity.centred(0, 0, 16, 16, 0);

            assertTrue(footprint.dry((x, z) -> 63, (x, z) -> 63));
            assertFalse(
                    footprint.dry(
                            (x, z) -> 63,
                            (x, z) -> x == footprint.maxX() && z == footprint.maxZ() ? 60 : 63));
        }
    }

    @Nested
    @DisplayName("Method overlaps() behaves correctly")
    class OverlapsMethod {
        @Test
        void overlapsIsTrueForASharedColumnOrOneInsideTheOther() {
            FootprintEntity footprint = new FootprintEntity(0, 0, 9, 9);

            assertTrue(footprint.overlaps(new FootprintEntity(9, 9, 12, 12)));
            assertTrue(footprint.overlaps(new FootprintEntity(3, 3, 4, 4)));
            assertTrue(new FootprintEntity(3, 3, 4, 4).overlaps(footprint));
        }

        @Test
        void overlapsIsFalseForNeighboursAndForSharingOnlyOneAxis() {
            FootprintEntity footprint = new FootprintEntity(0, 0, 9, 9);

            assertFalse(footprint.overlaps(new FootprintEntity(10, 0, 19, 9)));
            assertFalse(footprint.overlaps(new FootprintEntity(0, -5, 9, -1)));
        }
    }
}
