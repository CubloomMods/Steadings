package com.steadings.core.constants;

/**
 * A face of the anchor. The four walls are in the order a quarter turn clockwise, seen from above,
 * takes each to the next.
 */
public enum Side {
    /** The wall that faces north in the template. */
    NORTH,

    /** The wall that faces east in the template. */
    EAST,

    /** The wall that faces south in the template. */
    SOUTH,

    /** The wall that faces west in the template. */
    WEST,

    /** The top face. */
    TOP,

    /** The bottom face. */
    BOTTOM;

    private static final int WALLS = 4;

    /** Whether this is one of the four walls, which turn with the building. */
    public boolean isWall() {
        return ordinal() < WALLS;
    }

    /** Where this face is once the building is turned so many quarters clockwise. */
    public Side turned(int quarters) {
        return isWall() ? values()[Math.floorMod(ordinal() + quarters, WALLS)] : this;
    }
}
