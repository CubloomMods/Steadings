package com.steadings.features.landmark.domain.entities;

import java.util.Arrays;
import java.util.OptionalInt;

/**
 * How far each column around a building's floor lies from it, worked out once and then only read.
 * Columns are counted from the same origin as the floor's.
 */
public final class DistanceFieldEntity {
    private final int minX;
    private final int minZ;
    private final int width;
    private final int[] distances;

    /**
     * A field over a rectangle starting at a column, holding its rows one after another; a column
     * with no floor near enough holds -1.
     */
    public DistanceFieldEntity(int minX, int minZ, int width, int[] distances) {
        this.minX = minX;
        this.minZ = minZ;
        this.width = width;
        this.distances = distances.clone();
    }

    /** Whether no column is near a floor, as for a building with nothing solid at its bottom. */
    public boolean isEmpty() {
        return Arrays.stream(distances).allMatch(distance -> distance < 0);
    }

    /** Blocks to the floor: 0 under it, and empty where none is near enough. */
    public OptionalInt at(int x, int z) {
        int across = x - minX;
        int along = z - minZ;
        if (across < 0 || across >= width || along < 0 || along >= distances.length / width)
            return OptionalInt.empty();
        int distance = distances[along * width + across];
        return distance < 0 ? OptionalInt.empty() : OptionalInt.of(distance);
    }
}
