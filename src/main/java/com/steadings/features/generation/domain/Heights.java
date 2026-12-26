package com.steadings.features.generation.domain;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntSupplier;

/**
 * Ground heights already worked out, up to a limit. A height comes from the terrain noise, which is
 * slow and always gives the same answer in one world and dimension, so forgetting one only costs
 * time and never changes a result. One instance belongs to one dimension of one world and may be
 * asked from any thread.
 *
 * @param <K> which height is meant
 */
public final class Heights<K> {
    private record Column<K>(K kind, int x, int z) {}

    private final int limit;
    private final Map<Column<K>, Integer> known = new ConcurrentHashMap<>();

    /**
     * @param limit how many heights to keep; on reaching it all are forgotten
     */
    public Heights(int limit) {
        this.limit = limit;
    }

    /** The height of one column, worked out by {@code ask} unless it is still known. */
    public int at(K kind, int x, int z, IntSupplier ask) {
        Column<K> column = new Column<>(kind, x, z);
        Integer height = known.get(column);
        if (height != null) return height;
        // Worked out without holding a lock: two threads may both do it and get the same answer.
        int worked = ask.getAsInt();
        if (known.size() >= limit) known.clear();
        known.put(column, worked);
        return worked;
    }
}
