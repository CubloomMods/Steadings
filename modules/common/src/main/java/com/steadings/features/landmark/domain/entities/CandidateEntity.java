package com.steadings.features.landmark.domain.entities;

/** A chunk where a landmark could start. */
public record CandidateEntity(
        String landmark,
        int chunkX,
        int chunkZ,
        long priority,
        /** The ground its building would cover there. */
        FootprintEntity footprint) {
    /** Whether both are the same landmark in the same chunk. */
    public boolean samePlace(CandidateEntity other) {
        return chunkX == other.chunkX && chunkZ == other.chunkZ && landmark.equals(other.landmark);
    }

    /** Whether their buildings would stand on any of the same columns. */
    public boolean conflicts(CandidateEntity other) {
        return footprint.overlaps(other.footprint);
    }

    /** A total order: of two different candidates exactly one outranks the other. */
    public boolean outranks(CandidateEntity other) {
        return other.outrankedBy(landmark, chunkX, chunkZ, priority);
    }

    /**
     * Whether a landmark's candidate in a chunk, with this priority, would outrank this one. It
     * needs no footprint, so a rival that would lose is never worked out further.
     */
    public boolean outrankedBy(String other, int otherX, int otherZ, long otherPriority) {
        if (priority != otherPriority) return otherPriority > priority;
        int byLandmark = other.compareTo(landmark);
        if (byLandmark != 0) return byLandmark < 0;
        return otherX != chunkX ? otherX < chunkX : otherZ < chunkZ;
    }
}
