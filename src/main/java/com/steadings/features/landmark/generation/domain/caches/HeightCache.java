package com.steadings.features.landmark.generation.domain.caches;

import com.steadings.features.landmark.generation.domain.entities.HeightColumnEntity;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntSupplier;

/**
 * Ground heights already worked out, up to a limit, for one dimension of one world, from any
 * thread. They come from terrain noise, which is slow and always answers the same, so forgetting
 * one only costs time. {@code K} says which height is meant.
 */
public final class HeightCache<K> {

    /** How many heights are kept before all are forgotten. */
    private final int limit;

    /** The heights worked out so far. */
    private final Map<HeightColumnEntity<K>, Integer> known = new ConcurrentHashMap<>();

    /** Remembers up to this many heights. */
    public HeightCache(int limit) {
        this.limit = limit;
    }

    /** The height of one column, worked out by {@code ask} unless it is still known. */
    public int at(K kind, int x, int z, IntSupplier ask) {
        HeightColumnEntity<K> column = new HeightColumnEntity<>(kind, x, z);
        Integer height = known.get(column);
        if (height != null) return height;
        // Worked out without holding a lock: two threads may both do it and get the same answer.
        int worked = ask.getAsInt();
        if (known.size() >= limit) known.clear();
        known.put(column, worked);
        return worked;
    }
}
