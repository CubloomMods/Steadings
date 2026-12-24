package com.steadings.anchor;

/** How an anchor hurts whatever is on or against it. */
public enum AnchorHazard {
    NONE,
    /** Burns what walks on it without sneaking, as a magma block does. */
    BURN,
    /** Hurts what touches it, as the landmark's {@code contactDamage} says. */
    CONTACT
}
