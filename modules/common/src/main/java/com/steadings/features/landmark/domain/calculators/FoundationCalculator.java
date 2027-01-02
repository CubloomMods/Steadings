package com.steadings.features.landmark.domain.calculators;

import static com.steadings.core.constants.Constants.Generation.SOIL_LAYERS;

import java.util.OptionalInt;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

/** How far a gap under a building goes, and what goes where in it. */
public final class FoundationCalculator {
    /** No instances: only static members. */
    private FoundationCalculator() {}

    /**
     * How many blocks under a floor lie above the ground: the first solid block at or below where
     * the world's terrain has its surface ends the gap. Solid blocks higher up are a shelf
     * Minecraft shaped under the building, with air below it. Empty when the gap is deeper than the
     * limit.
     */
    public static OptionalInt depth(int limit, int terrain, IntPredicate open) {
        return IntStream.rangeClosed(Math.max(1, terrain), limit + 1)
                .filter(below -> !open.test(below))
                .map(below -> below - 1)
                .findFirst();
    }

    /** Whether this far below a floor is still soil, with rock under it. */
    public static boolean soil(int below) {
        return below <= SOIL_LAYERS;
    }

    /** Which of some blocks a position gets; the same for a seed every time. */
    public static int pick(long seed, int x, int y, int z, int choices) {
        long mixed =
                seed
                        ^ (x * 0x9E3779B97F4A7C15L)
                        ^ (y * 0xD1B54A32D192ED03L)
                        ^ (z * 0xC2B2AE3D27D4EB4FL);
        mixed = (mixed ^ (mixed >>> 30)) * 0xBF58476D1CE4E5B9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94D049BB133111EBL;
        return (int) Math.floorMod(mixed ^ (mixed >>> 31), (long) choices);
    }
}
