package com.steadings.features.landmark.domain.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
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
    @DisplayName("Method floor() behaves correctly")
    class FloorMethod {
        private final FootprintEntity footprint = new FootprintEntity(0, 0, 40, 40);

        @Test
        void floorIsTheMiddleValueOfTheMiddleAndCorners() {
            // Middle 20, corners 0, 80 and the other two: heights x/10 + z/10.
            assertEquals(OptionalInt.of(4), footprint.floor(8, (x, z) -> x / 10 + z / 10));
        }

        @Test
        void floorIgnoresOneOddHeightRatherThanAveragingIt() {
            assertEquals(
                    OptionalInt.of(64),
                    footprint.floor(10, (x, z) -> x == 40 && z == 40 ? 74 : 64));
        }

        @Test
        void floorTakesItsMiddleInsideAFootprintLeftOfZero() {
            List<String> sampled = new ArrayList<>();
            new FootprintEntity(-6, -5, -2, -2)
                    .floor(
                            0,
                            (x, z) -> {
                                sampled.add(x + "," + z);
                                return 0;
                            });

            assertEquals("-4,-3", sampled.get(0));
        }

        @Test
        void floorIsEmptyOnlyWhenTheDropIsMoreThanAllowed() {
            IntBinaryOperator cliff = (x, z) -> x == 40 && z == 40 ? 54 : 64;

            assertEquals(OptionalInt.of(64), footprint.floor(10, cliff));
            assertEquals(OptionalInt.empty(), footprint.floor(9, cliff));
            assertEquals(OptionalInt.of(64), footprint.floor(Integer.MAX_VALUE, cliff));
        }

        @Test
        void floorLooksAtTheMiddleFirstAndStopsAtTheAnswer() {
            List<String> sampled = new ArrayList<>();
            footprint.floor(
                    0,
                    (x, z) -> {
                        sampled.add(x + "," + z);
                        return sampled.size();
                    });

            assertEquals(List.of("20,20", "0,0"), sampled);
        }

        @Test
        void floorTakesFiveSamplesHoweverLargeTheBuilding() {
            List<String> sampled = new ArrayList<>();
            new FootprintEntity(0, 0, 127, 2)
                    .floor(
                            0,
                            (x, z) -> {
                                sampled.add(x + "," + z);
                                return 0;
                            });

            assertEquals(List.of("64,1", "0,0", "127,2", "0,2", "127,0"), sampled);
        }
    }

    @Nested
    @DisplayName("Method dryMiddle() behaves correctly")
    class DryMiddleMethod {
        private final FootprintEntity footprint = new FootprintEntity(0, 0, 16, 16);

        @Test
        void dryMiddleIsFalseWithFluidAboveTheMiddle() {
            assertTrue(footprint.dryMiddle((x, z) -> 63, (x, z) -> 63));
            assertFalse(footprint.dryMiddle((x, z) -> 63, (x, z) -> x == 8 && z == 8 ? 60 : 63));
        }

        @Test
        void dryMiddleDoesNotLookAtTheCorners() {
            assertTrue(footprint.dryMiddle((x, z) -> 63, (x, z) -> x == 8 && z == 8 ? 63 : 60));
        }
    }

    @Nested
    @DisplayName("Method corners() behaves correctly")
    class CornersMethod {
        private final FootprintEntity footprint = new FootprintEntity(0, 0, 16, 16);

        @Test
        void cornersCountsEachCornerThatMatches() {
            assertEquals(4, footprint.corners((x, z) -> true));
            assertEquals(2, footprint.corners((x, z) -> x == 16));
            assertEquals(1, footprint.corners((x, z) -> x == 0 && z == 0));
        }

        @Test
        void cornersDoesNotAskAboutTheMiddle() {
            assertEquals(0, footprint.corners((x, z) -> x == 8 && z == 8));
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
