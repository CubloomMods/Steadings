package com.steadings.features.generation.domain;

/** The heights a building covers, in blocks, both ends included. */
public record Span(int bottom, int top) {
    /** Whether the two share a height. */
    public boolean meets(Span other) {
        return bottom <= other.top && other.bottom <= top;
    }
}
