package com.steadings.features.landmark.domain.calculators;

import static com.steadings.core.constants.Constants.Generation.SOIL_LAYERS;

import com.steadings.features.landmark.domain.entities.DistanceFieldEntity;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.IntBinaryOperator;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;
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

    /**
     * The lowest open block above the ground and under a floor: whatever lies over it floats. Empty
     * when the ground goes all the way up.
     */
    public static OptionalInt gap(int ground, int floor, IntPredicate open) {
        return IntStream.range(ground + 1, floor).filter(open).findFirst();
    }

    /**
     * Heights estimated from the columns a step apart, each asked for once, with the ones between
     * taken as lying evenly between them. For one thread.
     */
    public static IntBinaryOperator sampled(IntBinaryOperator exact, int step) {
        Map<List<Integer>, Integer> asked = new HashMap<>();
        IntBinaryOperator at =
                (x, z) -> asked.computeIfAbsent(List.of(x, z), key -> exact.applyAsInt(x, z));
        return (x, z) -> {
            int west = Math.floorDiv(x, step) * step;
            int north = Math.floorDiv(z, step) * step;
            double acrossX = (double) (x - west) / step;
            double acrossZ = (double) (z - north) / step;
            double near = between(at, west, north, step, acrossX);
            double far = acrossZ == 0 ? near : between(at, west, north + step, step, acrossX);
            return (int) Math.round(near + (far - near) * acrossZ);
        };
    }

    /** The height along a row, between its column and the next one a step further. */
    private static double between(IntBinaryOperator at, int west, int z, int step, double across) {
        int start = at.applyAsInt(west, z);
        if (across == 0) return start;
        return start + (at.applyAsInt(west + step, z) - start) * across;
    }

    /**
     * The ground's top block near an estimate of it: an estimate inside the ground climbs the solid
     * blocks above it, at most so many and staying under the floor.
     */
    public static int surface(int estimate, int floor, int most, IntPredicate open) {
        int y = estimate;
        if (y >= floor || open.test(y)) return y;
        while (y < estimate + most && y + 1 < floor && !open.test(y + 1)) y++;
        return y;
    }

    /** Whether this far below a floor is still soil, with rock under it. */
    public static boolean soil(int below) {
        return below <= SOIL_LAYERS;
    }

    /**
     * For every column within the reach of a floor, the blocks to the nearest column of it, rounded
     * up. Each column of the floor is its x and its z.
     */
    public static DistanceFieldEntity distances(List<int[]> floor, int reach) {
        if (floor.isEmpty()) return new DistanceFieldEntity(0, 0, 1, new int[] {-1});
        int minX = floor.stream().mapToInt(column -> column[0]).min().getAsInt() - reach;
        int minZ = floor.stream().mapToInt(column -> column[1]).min().getAsInt() - reach;
        int width =
                floor.stream().mapToInt(column -> column[0]).max().getAsInt() + reach - minX + 1;
        int depth =
                floor.stream().mapToInt(column -> column[1]).max().getAsInt() + reach - minZ + 1;
        boolean[] stands = new boolean[width * depth];
        floor.forEach(column -> stands[(column[1] - minZ) * width + column[0] - minX] = true);
        int[] squares = new int[width * depth];
        Arrays.fill(squares, Integer.MAX_VALUE);
        for (int[] column : floor) {
            int x = column[0] - minX;
            int z = column[1] - minZ;
            squares[z * width + x] = 0;
            // The floor's nearest column to anywhere off it is on its edge, so only those spread.
            if (inside(stands, width, x, z)) continue;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    int at = (z + dz) * width + x + dx;
                    squares[at] = Math.min(squares[at], dx * dx + dz * dz);
                }
            }
        }
        int[] distances =
                Arrays.stream(squares)
                        .map(square ->
                                square > reach * reach ? -1 : (int) Math.ceil(Math.sqrt(square)))
                        .toArray();
        return new DistanceFieldEntity(minX, minZ, width, distances);
    }

    /**
     * The columns around and inside a floor's rectangle, one wider each way, that it does not stand
     * on.
     */
    public static List<int[]> outside(List<int[]> floor) {
        if (floor.isEmpty()) return List.of();
        Set<List<Integer>> stands =
                floor.stream()
                        .map(column -> List.of(column[0], column[1]))
                        .collect(Collectors.toSet());
        IntSummaryStatistics across =
                floor.stream().mapToInt(column -> column[0]).summaryStatistics();
        IntSummaryStatistics along =
                floor.stream().mapToInt(column -> column[1]).summaryStatistics();
        return IntStream.rangeClosed(across.getMin() - 1, across.getMax() + 1)
                .boxed()
                .flatMap(x ->
                        IntStream.rangeClosed(along.getMin() - 1, along.getMax() + 1)
                                .filter(z -> !stands.contains(List.of(x, z)))
                                .mapToObj(z -> new int[] {x, z}))
                .toList();
    }

    /**
     * How thick an island is under a column so many blocks in from its edge: thin at the edge,
     * thicker inwards up to the limit, and uneven.
     */
    public static int islandThickness(int inward, int limit, int wobble) {
        return Math.min(limit, Math.max(1, inward * 2 + 1 + wobble));
    }

    /** Whether a floor goes on to all four sides of a column, in a field with room around it. */
    private static boolean inside(boolean[] stands, int width, int x, int z) {
        int at = z * width + x;
        return stands[at - 1] && stands[at + 1] && stands[at - width] && stands[at + width];
    }

    /** The top block of the slope that far out, always under the floor. */
    public static int slopeTop(int floor, int distance, int slope, int wobble) {
        return Math.min(floor - 1, floor - distance * slope + wobble);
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
