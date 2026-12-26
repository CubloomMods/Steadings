package com.steadings.features.generation.domain;

import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Which of two landmarks in conflict gets the place: two different ones that are too close, or any
 * two whose buildings would overlap. A candidate yields to any higher ranked one that could
 * generate there, whether or not that one in turn yields to a third. This needs no memory of what
 * has generated, does not depend on the order of the questions and never chains further than the
 * neighbours; the cost is that a place is now and then left empty.
 */
public final class Spacing {
    private Spacing() {}

    /**
     * @param eligible whether a rival could generate if it had no neighbours; asked only of rivals
     *     that would win
     */
    public static boolean yields(
            Candidate self, Stream<Candidate> rivals, Predicate<Candidate> eligible) {
        return rivals.anyMatch(rival ->
                !self.samePlace(rival)
                        && self.conflicts(rival)
                        && rival.outranks(self)
                        && eligible.test(rival));
    }

    /**
     * Whether a winner in conflict, and able to generate, really takes the place. Two buildings
     * whose heights follow different rules, such as one underground and one on the surface, can
     * share columns without ever touching.
     *
     * @param sameGround whether both get their height from the same surface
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
