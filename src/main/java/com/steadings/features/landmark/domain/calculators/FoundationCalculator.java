package com.steadings.features.landmark.domain.calculators;

import java.util.OptionalInt;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

/** How far a gap under a building goes. */
public final class FoundationCalculator {
    /** No instances: only static members. */
    private FoundationCalculator() {}

    /**
     * The open blocks under a floor before the first solid one, given whether the block so many
     * below it is open. Empty when the gap is deeper than the limit.
     */
    public static OptionalInt depth(int limit, IntPredicate open) {
        return IntStream.rangeClosed(1, limit + 1)
                .filter(below -> !open.test(below))
                .map(below -> below - 1)
                .findFirst();
    }
}
