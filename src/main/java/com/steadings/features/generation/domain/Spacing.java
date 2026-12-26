package com.steadings.features.generation.domain;

import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Which of two landmarks gets the place when they are too close or would overlap. A candidate
 * yields to any higher ranked one that could generate there, so nothing generated is remembered and
 * order does not matter; the cost is a place now and then left empty.
 */
public final class Spacing {
    /** No instances: only static members. */
    private Spacing() {}

    /** Whether a candidate gives up its place to a higher ranked rival that could generate. */
    public static boolean yields(
            Candidate self, Stream<Candidate> rivals, Predicate<Candidate> eligible) {
        return rivals.anyMatch(rival ->
                !self.samePlace(rival)
                        && self.conflicts(rival)
                        && rival.outranks(self)
                        && eligible.test(rival));
    }

    /**
     * Whether a winner in conflict, able to generate, really takes the place: two buildings whose
     * heights follow different rules can share columns without touching. {@code sameGround} is
     * whether both take their height from the same surface.
     */
    public static boolean clashes(
            Candidate self,
            Candidate rival,
            boolean sameGround,
            Span selfHeights,
            Span rivalHeights) {
        return self.keptApart(rival) || sameGround || selfHeights.meets(rivalHeights);
    }

    /**
     * The cells of a random spread grid that have a chunk within reach of a chunk, along one axis.
     */
    public static IntStream cells(int chunk, int reach, int spacing) {
        return IntStream.rangeClosed(
                Math.floorDiv(chunk - reach, spacing), Math.floorDiv(chunk + reach, spacing));
    }
}
