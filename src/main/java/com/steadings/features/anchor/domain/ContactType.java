package com.steadings.features.anchor.domain;

/** How a face of an anchor hurts what touches it, and how much unless the landmark says. */
public enum ContactType {
    /** As a cactus. */
    PRICK(1.0F),
    /** As fire, which also sets alight. */
    FIRE(1.0F),
    /** As lava: hard, and alight for long. */
    LAVA(4.0F),
    /** Hurts and gives the wither effect. */
    WITHER(1.0F),
    /** As a magma block: not while sneaking. */
    MAGMA(1.0F),
    /** Not at all, which also takes away a magma block's own burn on the face it is written for. */
    NONE(0.0F);

    private final float damage;

    ContactType(float damage) {
        this.damage = damage;
    }

    public float damage() {
        return damage;
    }
}
