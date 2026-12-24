package com.steadings.features.locate;

import java.util.List;
import java.util.Optional;
import java.util.function.ToLongFunction;

/**
 * The order in which Minecraft's /locate looks for a structure: square rings of placement cells,
 * outwards from the searcher's. Within a ring each placement gives its first hit, the closest of
 * those wins, and no later ring is looked at.
 */
final class RingSearch {
    /** What a placement has in the cell this many cells away, if it counts. */
    @FunctionalInterface
    interface Cells<P, T> {
        /** What one cell of a placement holds, when it holds a match. */
        Optional<T> at(P placement, int cellX, int cellZ);
    }

    private RingSearch() {}

    /**
     * The nearest match on the closest ring of cells that has one, or nothing within that many
     * rings.
     */
    static <P, T> Optional<T> first(
            int rings, List<P> placements, Cells<P, T> cells, ToLongFunction<T> distance) {
        for (int ring = 0; ring <= rings; ring++) {
            T best = null;
            for (P placement : placements) {
                Optional<T> found = onRing(ring, placement, cells);
                if (found.isPresent()
                        && (best == null
                                || distance.applyAsLong(found.get())
                                        < distance.applyAsLong(best))) {
                    best = found.get();
                }
            }
            if (best != null) return Optional.of(best);
        }
        return Optional.empty();
    }

    /** The first match on the edge of one square ring of cells. */
    private static <P, T> Optional<T> onRing(int ring, P placement, Cells<P, T> cells) {
        for (int x = -ring; x <= ring; x++) {
            // The two outer columns are whole; of the others only the ends belong to the ring.
            int step = Math.abs(x) == ring ? 1 : 2 * ring;
            for (int z = -ring; z <= ring; z += step) {
                Optional<T> found = cells.at(placement, x, z);
                if (found.isPresent()) return found;
            }
        }
        return Optional.empty();
    }
}
