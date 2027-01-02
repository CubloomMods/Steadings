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
    @DisplayName("Method gap() behaves correctly")
    class GapMethod {
        @Test
        void gapIsTheLowestOpenBlockUnderALedge() {
            // Ground up to 60, air from 61 to 65, a ledge at 66 and 67 under a floor at 70.
            var gap = FoundationCalculator.gap(60, 70, y -> y != 66 && y != 67);

            assertEquals(OptionalInt.of(61), gap);
        }

        @Test
        void gapIsEmptyWhenTheGroundGoesUpToTheFloor() {
            assertEquals(OptionalInt.empty(), FoundationCalculator.gap(60, 70, y -> false));
        }

        @Test
        void gapLeavesOutTheGroundAndTheFloor() {
            assertEquals(OptionalInt.empty(), FoundationCalculator.gap(60, 70, y -> y <= 60));
            assertEquals(OptionalInt.empty(), FoundationCalculator.gap(60, 70, y -> y >= 70));
        }

        @Test
        void gapIsEmptyWhenTheGroundStandsAboveTheFloor() {
            assertEquals(OptionalInt.empty(), FoundationCalculator.gap(75, 70, y -> true));
        }
    }

    @Nested
    @DisplayName("Method sampled() behaves correctly")
    class SampledMethod {
        @Test
        void sampledIsExactOnTheColumnsAskedFor() {
            var heights = FoundationCalculator.sampled((x, z) -> x * 10 + z, 4);

            assertEquals(84, heights.applyAsInt(8, 4));
            assertEquals(-48, heights.applyAsInt(-4, -8));
        }

        @Test
        void sampledLiesEvenlyBetweenTheColumnsAskedFor() {
            var heights = FoundationCalculator.sampled((x, z) -> x * 2 + z, 4);

            assertEquals(5, heights.applyAsInt(2, 1));
            assertEquals(-7, heights.applyAsInt(-3, -1));
        }

        @Test
        void sampledAsksForEachColumnOnceWithTheCorrectParameters() {
            List<String> asked = new ArrayList<>();
            var heights =
                    FoundationCalculator.sampled(
                            (x, z) -> {
                                asked.add(x + "," + z);
                                return 0;
                            },
                            4);

            for (int x = 0; x < 4; x++) {
                for (int z = 0; z < 4; z++) assertEquals(0, heights.applyAsInt(x, z));
            }

            assertEquals(Set.of("0,0", "4,0", "0,4", "4,4"), Set.copyOf(asked));
            assertEquals(4, asked.size());
        }
    }

    @Nested
    @DisplayName("Method surface() behaves correctly")
    class SurfaceMethod {
        @Test
        void surfaceClimbsFromInsideTheGroundToItsTop() {
            assertEquals(63, FoundationCalculator.surface(61, 80, 4, y -> y > 63));
        }

        @Test
        void surfaceKeepsAnEstimateInTheOpen() {
            assertEquals(70, FoundationCalculator.surface(70, 80, 4, y -> y > 63));
        }

        @Test
        void surfaceClimbsNoMoreThanAsked() {
            assertEquals(64, FoundationCalculator.surface(60, 80, 4, y -> false));
        }

        @Test
        void surfaceStaysUnderTheFloor() {
            assertEquals(62, FoundationCalculator.surface(61, 63, 4, y -> false));
            assertEquals(70, FoundationCalculator.surface(70, 63, 4, y -> false));
        }
    }

    @Nested
    @DisplayName("Method outside() behaves correctly")
    class OutsideMethod {
        @Test
        void outsideIsTheRingAroundASolidFloor() {
            var outside = FoundationCalculator.outside(List.of(new int[] {0, 0}));

            assertEquals(8, outside.size());
            assertTrue(outside.stream().noneMatch(column -> column[0] == 0 && column[1] == 0));
        }

        @Test
        void outsideHoldsTheEmptyColumnsInsideTheFloorsRectangle() {
            // A ring three wide around one empty column.
            List<int[]> floor = new ArrayList<>();
            for (int x = 0; x < 3; x++) {
                for (int z = 0; z < 3; z++) {
                    if (x != 1 || z != 1) floor.add(new int[] {x, z});
                }
            }

            var outside = FoundationCalculator.outside(floor);

            assertTrue(outside.stream().anyMatch(column -> column[0] == 1 && column[1] == 1));
            assertEquals(25 - 8, outside.size());
        }

        @Test
        void outsideIsEmptyForAFloorWithNoColumns() {
            assertEquals(List.of(), FoundationCalculator.outside(List.of()));
        }
    }

    @Nested
    @DisplayName("Method islandThickness() behaves correctly")
    class IslandThicknessMethod {
        @Test
        void islandThicknessGrowsInwardsFromTheEdge() {
            assertEquals(3, FoundationCalculator.islandThickness(1, 10, 0));
            assertEquals(7, FoundationCalculator.islandThickness(3, 10, 0));
        }

        @Test
        void islandThicknessStopsAtTheLimit() {
            assertEquals(10, FoundationCalculator.islandThickness(9, 10, 2));
            assertEquals(0, FoundationCalculator.islandThickness(3, 0, 0));
        }

        @Test
        void islandThicknessIsAtLeastOneBlock() {
            assertEquals(1, FoundationCalculator.islandThickness(1, 10, -5));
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

    @Nested
    @DisplayName("Method distances() behaves correctly")
    class DistancesMethod {
        // A floor of one column at 0, 0.
        private OptionalInt distance(int x, int z) {
            return FoundationCalculator.distances(List.of(new int[] {0, 0}), 12).at(x, z);
        }

        @Test
        void distancesAreZeroUnderTheFloor() {
            assertEquals(OptionalInt.of(0), distance(0, 0));
        }

        @Test
        void distancesRoundUpToTheNearestColumnOfTheFloor() {
            assertEquals(OptionalInt.of(3), distance(-3, 0));
            assertEquals(OptionalInt.of(5), distance(3, 4));
            assertEquals(OptionalInt.of(2), distance(1, 1));
        }

        @Test
        void distancesAreEmptyPastTheReach() {
            assertEquals(OptionalInt.of(12), distance(0, 12));
            assertEquals(OptionalInt.empty(), distance(0, 13));
            assertEquals(OptionalInt.empty(), distance(9, 9));
            assertEquals(OptionalInt.empty(), distance(40, -40));
        }

        @Test
        void distancesAreEmptyForAFloorWithNoColumns() {
            var field = FoundationCalculator.distances(List.of(), 12);

            assertTrue(field.isEmpty());
            assertEquals(OptionalInt.empty(), field.at(0, 0));
        }

        @Test
        void distancesAreNotEmptyForAFloorWithAColumn() {
            assertFalse(FoundationCalculator.distances(List.of(new int[] {0, 0}), 12).isEmpty());
        }

        @Test
        void distancesOfAnLShapedFloorAreThoseToItsNearestColumn() {
            // Arms three wide, away from the origin, so that the floor has columns inside it.
            List<int[]> floor = new ArrayList<>();
            for (int x = -4; x < 16; x++) {
                for (int z = 7; z < 27; z++) {
                    if (x < -1 || z < 10) floor.add(new int[] {x, z});
                }
            }

            var field = FoundationCalculator.distances(floor, 12);

            for (int x = -20; x < 32; x++) {
                for (int z = -10; z < 42; z++) {
                    int atX = x;
                    int atZ = z;
                    double nearest =
                            floor.stream()
                                    .mapToDouble(
                                            column -> Math.hypot(column[0] - atX, column[1] - atZ))
                                    .min()
                                    .getAsDouble();
                    assertEquals(
                            nearest > 12
                                    ? OptionalInt.empty()
                                    : OptionalInt.of((int) Math.ceil(nearest)),
                            field.at(x, z),
                            x + ", " + z);
                }
            }
        }
    }

    @Nested
    @DisplayName("Method slopeTop() behaves correctly")
    class SlopeTopMethod {
        @Test
        void slopeTopDropsByTheSlopeForEachBlockOut() {
            assertEquals(67, FoundationCalculator.slopeTop(70, 3, 1, 0));
            assertEquals(60, FoundationCalculator.slopeTop(70, 5, 2, 0));
            assertEquals(68, FoundationCalculator.slopeTop(70, 3, 1, 1));
        }

        @Test
        void slopeTopStaysUnderTheFloor() {
            assertEquals(69, FoundationCalculator.slopeTop(70, 1, 1, 2));
        }
    }
}
