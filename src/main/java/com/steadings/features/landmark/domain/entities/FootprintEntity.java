package com.steadings.features.landmark.domain.entities;

import java.util.Arrays;
import java.util.OptionalInt;
import java.util.function.BiPredicate;
import java.util.function.IntBinaryOperator;
import java.util.stream.Stream;

/** The ground a building covers, in blocks, both ends included. */
public record FootprintEntity(int minX, int minZ, int maxX, int maxZ) {

    /** How many columns are looked at: the middle and the four corners. */
    private static final int SAMPLES = 5;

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
     * The height a building stands at here: the middle value of the heights under its middle and
     * corners, or empty when they differ by more than allowed. Stops once that is certain.
     */
    public OptionalInt floor(int allowedDrop, IntBinaryOperator height) {
        int[] heights = new int[SAMPLES];
        int[] range = {Integer.MAX_VALUE, Integer.MIN_VALUE};
        int[] taken = {0};
        boolean level =
                samples()
                        .allMatch(column -> {
                            int ground = height.applyAsInt(column[0], column[1]);
                            heights[taken[0]++] = ground;
                            range[0] = Math.min(range[0], ground);
                            range[1] = Math.max(range[1], ground);
                            return (long) range[1] - range[0] <= allowedDrop;
                        });
        if (!level) return OptionalInt.empty();
        Arrays.sort(heights);
        return OptionalInt.of(heights[SAMPLES / 2]);
    }

    /**
     * Whether neither the middle nor a corner has anything above its solid ground: the surface and
     * the floor under fluids are the same height.
     */
    public boolean dry(IntBinaryOperator surface, IntBinaryOperator floor) {
        return samples()
                .allMatch(column ->
                        surface.applyAsInt(column[0], column[1])
                                == floor.applyAsInt(column[0], column[1]));
    }

    /** Whether any corner is as asked. */
    public boolean anyCorner(BiPredicate<Integer, Integer> column) {
        return samples().skip(1).anyMatch(corner -> column.test(corner[0], corner[1]));
    }

    /** The middle and then the four corners, each as x and z. */
    private Stream<int[]> samples() {
        return Stream.of(
                new int[] {Math.floorDiv(minX + maxX + 1, 2), Math.floorDiv(minZ + maxZ + 1, 2)},
                new int[] {minX, minZ},
                new int[] {maxX, maxZ},
                new int[] {minX, maxZ},
                new int[] {maxX, minZ});
    }
}
