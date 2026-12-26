package com.steadings.features.tools;

import java.util.Optional;

/** What a placement has in the cell this many cells away, if it counts. */
@FunctionalInterface
interface RingCells<P, T> {
    /** What one cell of a placement holds, when it holds a match. */
    Optional<T> at(P placement, int cellX, int cellZ);
}
