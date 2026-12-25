package com.steadings.features.generation;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntSupplier;

/**
 * Ground heights already worked out. A height comes from the terrain noise, which is slow and
 * always gives the same answer in one world and dimension, so one that was asked before is not
 * worked out again. An instance belongs to one question on one thread.
 *
 * @param <K> which height is meant
 */
final class Heights<K> {
    private record Column<K>(K kind, int x, int z) {}

    private final Map<Column<K>, Integer> known = new HashMap<>();

    /** The height of one column, worked out by {@code ask} the first time only. */
    int at(K kind, int x, int z, IntSupplier ask) {
        return known.computeIfAbsent(new Column<>(kind, x, z), column -> ask.getAsInt());
    }
}
