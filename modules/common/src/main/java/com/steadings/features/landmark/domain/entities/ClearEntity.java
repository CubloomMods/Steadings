package com.steadings.features.landmark.domain.entities;

/** How many blocks are emptied around a building once it is placed. */
public record ClearEntity(int above, int below, int sides) {
    /** Nothing but the template's own space, what a landmark file that says nothing gets. */
    public static final ClearEntity NONE = new ClearEntity(0, 0, 0);
}
