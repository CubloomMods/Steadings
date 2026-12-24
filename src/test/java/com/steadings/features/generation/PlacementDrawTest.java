package com.steadings.features.generation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class PlacementDrawTest {
    private record Option(String name, int weight) {}

    private static final List<Option> OPTIONS = List.of(new Option("a", 1), new Option("b", 3));

    private static String variant(long seed, String landmark, int x, int z) {
        return PlacementDraw.variant(seed, landmark, x, z, OPTIONS, Option::weight).name();
    }

    @Test
    void theSameQuestionAlwaysGetsTheSameAnswer() {
        for (int x = -50; x < 50; x++) {
            assertEquals(variant(42, "hut", x, 7), variant(42, "hut", x, 7));
            assertEquals(
                    PlacementDraw.quarterTurns(42, "hut", x, 7),
                    PlacementDraw.quarterTurns(42, "hut", x, 7));
            assertEquals(
                    PlacementDraw.priority(42, "hut", x, 7),
                    PlacementDraw.priority(42, "hut", x, 7));
        }
    }

    /** Pinned: a change here would change buildings in worlds that already exist. */
    @Test
    void theDrawsDoNotChangeBetweenVersions() {
        assertEquals(
                "a a a b b b a b",
                IntStream.range(0, 8)
                        .mapToObj(x -> variant(1234L, "hut", x, 0))
                        .collect(Collectors.joining(" ")));
    }

    @Test
    void seedsLandmarksAndPositionsEachChangeTheAnswers() {
        List<Long> reference =
                IntStream.range(0, 16)
                        .mapToObj(x -> PlacementDraw.priority(1, "hut", x, 0))
                        .toList();

        assertEquals(16, reference.stream().distinct().count());
        assertTrue(
                IntStream.range(0, 16)
                        .noneMatch(
                                x -> PlacementDraw.priority(2, "hut", x, 0) == reference.get(x)));
        assertTrue(
                IntStream.range(0, 16)
                        .noneMatch(
                                x -> PlacementDraw.priority(1, "tower", x, 0) == reference.get(x)));
        assertTrue(
                IntStream.range(0, 16)
                        .noneMatch(x ->
                                PlacementDraw.priority(1, "hut", 0, x + 1) == reference.get(x)));
    }

    @Test
    void weightsSetHowOftenAVariantIsDrawn() {
        long b =
                LongStream.range(0, 40_000)
                        .filter(seed -> variant(seed, "hut", 3, -9).equals("b"))
                        .count();

        assertTrue(b > 29_000 && b < 31_000, "3 of 4 expected, was " + b);
    }

    @Test
    void everyRotationIsDrawn() {
        assertEquals(
                List.of(0, 1, 2, 3),
                IntStream.range(0, 100)
                        .map(x -> PlacementDraw.quarterTurns(9, "hut", x, 0))
                        .distinct()
                        .sorted()
                        .boxed()
                        .toList());
    }

    @Test
    void aSingleOptionIsAlwaysDrawnHoweverHeavy() {
        List<Option> one = List.of(new Option("only", Integer.MAX_VALUE));

        assertEquals(
                "only",
                PlacementDraw.variant(
                                -1L,
                                "hut",
                                Integer.MIN_VALUE,
                                Integer.MAX_VALUE,
                                one,
                                Option::weight)
                        .name());
    }
}
