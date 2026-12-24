package com.steadings.features.generation;

/**
 * A chunk where a landmark could start.
 *
 * @param minDistance how many chunks this landmark wants between itself and the start of a
 *     different Steadings landmark
 */
public record Candidate(String landmark, int chunkX, int chunkZ, int minDistance, long priority) {
    /**
     * Measured as a square, as Minecraft's exclusion zones are. The larger of the two distances
     * counts.
     */
    public boolean tooClose(Candidate other) {
        long apart =
                Math.max(
                        Math.abs((long) chunkX - other.chunkX),
                        Math.abs((long) chunkZ - other.chunkZ));
        return apart < Math.max(minDistance, other.minDistance);
    }

    /** A total order: of two different candidates exactly one outranks the other. */
    public boolean outranks(Candidate other) {
        if (priority != other.priority) return priority > other.priority;
        int byLandmark = landmark.compareTo(other.landmark);
        if (byLandmark != 0) return byLandmark < 0;
        return chunkX != other.chunkX ? chunkX < other.chunkX : chunkZ < other.chunkZ;
    }
}
