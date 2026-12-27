package com.steadings.features.tools.domain.states;

import com.steadings.features.tools.domain.gateways.RingCellGateway;
import java.util.List;
import java.util.Optional;
import java.util.function.ToLongFunction;

/**
 * A search in the order in which Minecraft's /locate looks for a structure, one cell at a time:
 * square rings of placement cells, outwards from the searcher's. Within a ring each placement gives
 * its first hit, the closest of those wins, and no later ring is looked at.
 */
public final class LocateSearchState<P, T> {
    /** The furthest ring looked at. */
    private final int rings;

    /** What is searched, each on every ring. */
    private final List<P> placements;

    /** What a placement has in a cell. */
    private final RingCellGateway<P, T> cells;

    /** How far a match is from the searcher. */
    private final ToLongFunction<T> distance;

    /** The ring being walked. */
    private int ring;

    /** Which placement is being walked. */
    private int index;

    /** The column of the next cell. */
    private int x;

    /** The row of the next cell. */
    private int z;

    /** The closest match of the ring so far, or null. */
    private T best;

    /** Whether the search has ended. */
    private boolean done;

    /** A search out to this many rings; nothing is looked at before the first advance. */
    public LocateSearchState(
            int rings,
            List<P> placements,
            RingCellGateway<P, T> cells,
            ToLongFunction<T> distance) {
        this.rings = rings;
        this.placements = List.copyOf(placements);
        this.cells = cells;
        this.distance = distance;
        this.done = placements.isEmpty() || rings < 0;
    }

    /** Looks at the next cell, unless the search has ended. */
    public void advance() {
        if (done) return;
        Optional<T> found = cells.at(placements.get(index), x, z);
        if (found.isPresent()) {
            if (best == null || distance.applyAsLong(found.get()) < distance.applyAsLong(best)) {
                best = found.get();
            }
            nextPlacement();
            return;
        }
        // The two outer columns are whole; of the others only the ends belong to the ring.
        z += Math.abs(x) == ring ? 1 : 2 * ring;
        if (z <= ring) return;
        x++;
        z = -ring;
        if (x > ring) nextPlacement();
    }

    /** Whether there is nothing left to look at. */
    public boolean done() {
        return done;
    }

    /** The match, once the search has ended with one. */
    public Optional<T> found() {
        return done ? Optional.ofNullable(best) : Optional.empty();
    }

    /** Goes to the next placement of the ring, and after the last one to the next ring. */
    private void nextPlacement() {
        index++;
        if (index == placements.size()) {
            if (best != null || ring == rings) {
                done = true;
                return;
            }
            ring++;
            index = 0;
        }
        x = -ring;
        z = -ring;
    }
}
