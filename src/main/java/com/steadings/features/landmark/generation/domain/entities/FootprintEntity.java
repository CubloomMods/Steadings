package com.steadings.features.landmark.generation.domain.entities;

import static com.steadings.core.constants.Constants.Generation.MAX_SAMPLES_PER_SIDE;
import static com.steadings.core.constants.Constants.Generation.SAMPLE_STEP;

import java.util.function.BiPredicate;
import java.util.function.IntBinaryOperator;
import java.util.stream.IntStream;

/** The ground a building covers, in blocks, both ends included. */
public record FootprintEntity(int minX, int minZ, int maxX, int maxZ) {

    /** A template of sizeX by sizeZ blocks, turned by quarter turns and centred on a column. */
    public static FootprintEntity centred(int x, int z, int sizeX, int sizeZ, int quarterTurns) {
        boolean sideways = quarterTurns % 2 != 0;
        int width = sideways ? sizeZ : sizeX;
        int depth = sideways ? sizeX : sizeZ;
        int minX = x - width / 2;
        int minZ = z - depth / 2;
        return new FootprintEntity(minX, minZ, minX + width - 1, minZ + depth - 1);
    }

    /** Whether the two buildings would stand on any of the same columns. */
    public boolean overlaps(FootprintEntity other) {
        return minX <= other.maxX && other.minX <= maxX && minZ <= other.maxZ && other.minZ <= maxZ;
    }

    /** The longer of its two sides, in blocks. */
    public int longestSide() {
        return Math.max(maxX - minX, maxZ - minZ) + 1;
    }

    /**
     * Whether the ground differs by no more than allowed between the sampled columns. Stops at the
     * first column that settles the answer.
     */
    public boolean level(int allowedDifference, IntBinaryOperator height) {
        int[] range = {Integer.MAX_VALUE, Integer.MIN_VALUE};
        return everySample((x, z) -> {
            int ground = height.applyAsInt(x, z);
            range[0] = Math.min(range[0], ground);
            range[1] = Math.max(range[1], ground);
            return range[1] - range[0] <= allowedDifference;
        });
    }

    /**
     * Whether no sampled column has anything above its solid ground: the surface and the floor
     * under fluids are the same height.
     */
    public boolean dry(IntBinaryOperator surface, IntBinaryOperator floor) {
        return everySample((x, z) -> surface.applyAsInt(x, z) == floor.applyAsInt(x, z));
    }

    /**
     * A grid with both edges, about every {@value #SAMPLE_STEP} blocks and at most {@value
     * #MAX_SAMPLES_PER_SIDE} to a side. A narrow gap between samples goes unseen.
     */
    private boolean everySample(BiPredicate<Integer, Integer> column) {
        return samples(minX, maxX)
                .allMatch(x -> samples(minZ, maxZ).allMatch(z -> column.test(x, z)));
    }

    /** Where to sample along one side: both ends and evenly between them. */
    private static IntStream samples(int min, int max) {
        int length = max - min;
        int gaps = Math.min(MAX_SAMPLES_PER_SIDE - 1, Math.ceilDiv(length, SAMPLE_STEP));
        return gaps == 0
                ? IntStream.of(min)
                : IntStream.rangeClosed(0, gaps).map(i -> min + length * i / gaps);
    }
}
