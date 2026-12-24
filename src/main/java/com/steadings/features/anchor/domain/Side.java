package com.steadings.features.anchor.domain;

/**
 * A face of the anchor. The four walls are in the order a quarter turn clockwise, seen from above,
 * takes each to the next.
 */
public enum Side {
    NORTH,
    EAST,
    SOUTH,
    WEST,
    TOP,
    BOTTOM;

    private static final int WALLS = 4;

    public boolean isWall() {
        return ordinal() < WALLS;
    }

    /** Where this face is once the building is turned so many quarters clockwise. */
    public Side turned(int quarters) {
        return isWall() ? values()[Math.floorMod(ordinal() + quarters, WALLS)] : this;
    }
}
