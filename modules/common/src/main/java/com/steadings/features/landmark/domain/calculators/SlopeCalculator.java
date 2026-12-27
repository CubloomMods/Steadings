package com.steadings.features.landmark.domain.calculators;

import static com.steadings.core.constants.Constants.Generation.NEIGHBOUR_LEDGE;
import static com.steadings.core.constants.Constants.Generation.SLOPE_RISE;
import static com.steadings.core.constants.Constants.Generation.WOBBLE_CELL;

import com.steadings.features.landmark.domain.entities.FootprintEntity;

/** The shape the ground is lowered to around a building. */
public final class SlopeCalculator {
    /** No instances: only static members. */
    private SlopeCalculator() {}

    /** Blocks from a column to the nearest one of a footprint, rounded up; 0 inside it. */
    public static int distance(FootprintEntity footprint, int x, int z) {
        int dx = Math.max(0, Math.max(footprint.minX() - x, x - footprint.maxX()));
        int dz = Math.max(0, Math.max(footprint.minZ() - z, z - footprint.maxZ()));
        return (int) Math.ceil(Math.hypot(dx, dz));
    }

    /** The highest the ground may stay that far from the walls, level right beside them. */
    public static int ceiling(int floor, int distance, int wobble) {
        return distance <= 1 ? floor : floor + (distance - 1) * SLOPE_RISE + wobble;
    }

    /** The lowest the ground may go that far from another landmark standing at a height. */
    public static int support(int floor, int distance) {
        return floor - Math.max(0, distance - NEIGHBOUR_LEDGE) * SLOPE_RISE;
    }

    /**
     * Whether a column must be left because another landmark, reaching up to a height, stands on it
     * and rises above where the ground would be lowered to.
     */
    public static boolean keeps(FootprintEntity other, int otherTop, int x, int z, int height) {
        return otherTop > height && distance(other, x, z) == 0;
    }

    /** From -1 to 2, changing gently from column to column; the same for a seed every time. */
    public static int wobble(long seed, int x, int z) {
        int cellX = Math.floorDiv(x, WOBBLE_CELL);
        int cellZ = Math.floorDiv(z, WOBBLE_CELL);
        double acrossX = (double) Math.floorMod(x, WOBBLE_CELL) / WOBBLE_CELL;
        double acrossZ = (double) Math.floorMod(z, WOBBLE_CELL) / WOBBLE_CELL;
        double near = mix(corner(seed, cellX, cellZ), corner(seed, cellX + 1, cellZ), acrossX);
        double far =
                mix(corner(seed, cellX, cellZ + 1), corner(seed, cellX + 1, cellZ + 1), acrossX);
        return (int) Math.floor(mix(near, far, acrossZ) * 4) - 1;
    }

    /** A number from 0 up to 1 for one corner of the grid. */
    private static double corner(long seed, int x, int z) {
        long mixed = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        mixed = (mixed ^ (mixed >>> 30)) * 0xBF58476D1CE4E5B9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94D049BB133111EBL;
        return (double) ((mixed ^ (mixed >>> 31)) >>> 11) * 0x1.0p-53;
    }

    /** The value part of the way from one to the other. */
    private static double mix(double from, double to, double part) {
        return from + (to - from) * part;
    }
}
