package com.steadings.features.anchor.domain.calculators;

import static com.steadings.core.constants.Constants.Anchor.TOUCH_EPSILON;
import static com.steadings.core.constants.Constants.Anchor.TOUCH_REACH;

import com.steadings.core.constants.Enums.Side;
import com.steadings.features.anchor.domain.entities.TouchBoxEntity;
import java.util.EnumSet;
import java.util.Set;

/** Which faces of a block's box something touches. */
public final class TouchCalculator {

    /** No instances: only static members. */
    private TouchCalculator() {}

    /**
     * A face is touched from in front of it; meeting only along an edge or at a corner touches
     * none. Something that is inside the block, as in a flower or in quicksand, touches them all.
     */
    public static Set<Side> sides(TouchBoxEntity thing, TouchBoxEntity block) {
        boolean alongX = overlap(thing.minX(), thing.maxX(), block.minX(), block.maxX());
        boolean alongY = overlap(thing.minY(), thing.maxY(), block.minY(), block.maxY());
        boolean alongZ = overlap(thing.minZ(), thing.maxZ(), block.minZ(), block.maxZ());
        if (alongX && alongY && alongZ) return EnumSet.allOf(Side.class);
        Set<Side> sides = EnumSet.noneOf(Side.class);
        if (alongX && alongZ) {
            if (inFront(thing.minY() - block.maxY())) sides.add(Side.TOP);
            if (inFront(block.minY() - thing.maxY())) sides.add(Side.BOTTOM);
        }
        if (alongX && alongY) {
            if (inFront(block.minZ() - thing.maxZ())) sides.add(Side.NORTH);
            if (inFront(thing.minZ() - block.maxZ())) sides.add(Side.SOUTH);
        }
        if (alongY && alongZ) {
            if (inFront(block.minX() - thing.maxX())) sides.add(Side.WEST);
            if (inFront(thing.minX() - block.maxX())) sides.add(Side.EAST);
        }
        return sides;
    }

    /** Whether two ranges share more than an edge. */
    private static boolean overlap(double min, double max, double otherMin, double otherMax) {
        return max > otherMin + TOUCH_EPSILON && min < otherMax - TOUCH_EPSILON;
    }

    /** Whether a gap between faces is small enough to count as touching. */
    private static boolean inFront(double gap) {
        return gap >= -TOUCH_EPSILON && gap <= TOUCH_REACH;
    }
}
