package com.steadings.features.tools.domain.calculators;

import com.steadings.core.constants.Constants;

/** What a search radius in blocks means for a search over placement cells. */
public final class SearchRadiusCalculator {

    /** No instances: only static members. */
    private SearchRadiusCalculator() {}

    /**
     * The rings that hold every cell a placement of this spacing, in chunks, has within the radius,
     * never more than the limit.
     */
    public static int rings(int radius, int spacing, int limit) {
        int cell = spacing * Constants.Locate.CHUNK_BLOCKS;
        // One more, since the searcher can stand at the far edge of their own cell.
        return Math.min(limit, -Math.floorDiv(-radius, cell) + 1);
    }

    /** Whether a column is no further from the searcher than the radius. */
    public static boolean within(int radius, int fromX, int fromZ, int x, int z) {
        long dx = x - (long) fromX;
        long dz = z - (long) fromZ;
        return dx * dx + dz * dz <= radius * (long) radius;
    }
}
