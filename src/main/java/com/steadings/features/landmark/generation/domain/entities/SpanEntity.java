package com.steadings.features.landmark.generation.domain.entities;

/** The heights a building covers, in blocks, both ends included. */
public record SpanEntity(int bottom, int top) {
    /** Whether the two share a height. */
    public boolean meets(SpanEntity other) {
        return bottom <= other.top && other.bottom <= top;
    }
}
