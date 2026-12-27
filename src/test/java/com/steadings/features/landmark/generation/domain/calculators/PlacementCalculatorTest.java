package com.steadings.features.landmark.generation.domain.calculators;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PlacementCalculatorTest {
    private record Option(String name, int weight) {}

    private static final List<Option> OPTIONS = List.of(new Option("a", 1), new Option("b", 3));

    private static String variant(long seed, String landmark, int x, int z) {
        return PlacementCalculator.variant(seed, landmark, x, z, OPTIONS, Option::weight).name();
    }

    @Nested
    @DisplayName("Class PlacementDraw behaves correctly")
    class WholeClass {
        @Test
        void everyDrawGivesTheSameAnswerToTheSameQuestion() {
            for (int x = -50; x < 50; x++) {
                assertEquals(variant(42, "hut", x, 7), variant(42, "hut", x, 7));
                assertEquals(
                        PlacementCalculator.quarterTurns(42, "hut", x, 7),
                        PlacementCalculator.quarterTurns(42, "hut", x, 7));
                assertEquals(
                        PlacementCalculator.priority(42, "hut", x, 7),
                        PlacementCalculator.priority(42, "hut", x, 7));
            }
        }
    }

    @Nested
    @DisplayName("Method variant() behaves correctly")
    class VariantMethod {
        /** Pinned: a change here would change buildings in worlds that already exist. */
        @Test
        void variantDrawsDoNotChangeBetweenVersions() {
            assertEquals(
                    "a a a b b b a b",
                    IntStream.range(0, 8)
                            .mapToObj(x -> variant(1234L, "hut", x, 0))
                            .collect(Collectors.joining(" ")));
        }

        @Test
        void variantIsDrawnAsOftenAsItsWeightSays() {
            long b =
                    LongStream.range(0, 40_000)
                            .filter(seed -> variant(seed, "hut", 3, -9).equals("b"))
                            .count();

            assertTrue(b > 29_000 && b < 31_000, "3 of 4 expected, was " + b);
        }

        @Test
        void variantAlwaysDrawsASingleOptionHoweverHeavy() {
            List<Option> one = List.of(new Option("only", Integer.MAX_VALUE));

            assertEquals(
                    "only",
                    PlacementCalculator.variant(
                                    -1L,
                                    "hut",
                                    Integer.MIN_VALUE,
                                    Integer.MAX_VALUE,
                                    one,
                                    Option::weight)
                            .name());
        }
    }

    @Nested
    @DisplayName("Method priority() behaves correctly")
    class PriorityMethod {
        @Test
        void priorityChangesWithSeedLandmarkAndPosition() {
            List<Long> reference =
                    IntStream.range(0, 16)
                            .mapToObj(x -> PlacementCalculator.priority(1, "hut", x, 0))
                            .toList();

            assertEquals(16, reference.stream().distinct().count());
            assertTrue(
                    IntStream.range(0, 16)
                            .noneMatch(x ->
                                    PlacementCalculator.priority(2, "hut", x, 0)
                                            == reference.get(x)));
            assertTrue(
                    IntStream.range(0, 16)
                            .noneMatch(x ->
                                    PlacementCalculator.priority(1, "tower", x, 0)
                                            == reference.get(x)));
            assertTrue(
                    IntStream.range(0, 16)
                            .noneMatch(x ->
                                    PlacementCalculator.priority(1, "hut", 0, x + 1)
                                            == reference.get(x)));
        }
    }

    @Nested
    @DisplayName("Method quarterTurns() behaves correctly")
    class QuarterTurnsMethod {
        @Test
        void quarterTurnsDrawsEveryRotation() {
            assertEquals(
                    List.of(0, 1, 2, 3),
                    IntStream.range(0, 100)
                            .map(x -> PlacementCalculator.quarterTurns(9, "hut", x, 0))
                            .distinct()
                            .sorted()
                            .boxed()
                            .toList());
        }

        @Test
        void quarterTurnsKeepsAFixedRotationInEveryChunk() {
            for (int x = 0; x < 20; x++)
                assertEquals(1, PlacementCalculator.quarterTurns(Optional.of(1), 9, "hut", x, 0));
        }

        @Test
        void quarterTurnsDrawsWithoutAFixedRotation() {
            for (int x = 0; x < 20; x++)
                assertEquals(
                        PlacementCalculator.quarterTurns(9, "hut", x, 0),
                        PlacementCalculator.quarterTurns(Optional.empty(), 9, "hut", x, 0));
        }
    }
}
