package com.steadings.features.anchor.domain;

import com.steadings.core.constants.Side;
import java.util.EnumSet;
import java.util.Set;

/** Which faces of a block's box something touches. */
public final class Touch {
    /** How far off a face still counts as touching it. */
    private static final double REACH = 0.01;

    private static final double EPSILON = 1.0E-6;

    private Touch() {}

    /** A box by its corners, x then y then z. */
    public record Box(
            double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {}

    /**
     * A face is touched from in front of it; meeting only along an edge or at a corner touches
     * none. Something that is inside the block, as in a flower or in quicksand, touches them all.
     */
    public static Set<Side> sides(Box thing, Box block) {
        boolean alongX = overlap(thing.minX, thing.maxX, block.minX, block.maxX);
        boolean alongY = overlap(thing.minY, thing.maxY, block.minY, block.maxY);
        boolean alongZ = overlap(thing.minZ, thing.maxZ, block.minZ, block.maxZ);
        if (alongX && alongY && alongZ) return EnumSet.allOf(Side.class);
        Set<Side> sides = EnumSet.noneOf(Side.class);
        if (alongX && alongZ) {
            if (inFront(thing.minY - block.maxY)) sides.add(Side.TOP);
            if (inFront(block.minY - thing.maxY)) sides.add(Side.BOTTOM);
        }
        if (alongX && alongY) {
            if (inFront(block.minZ - thing.maxZ)) sides.add(Side.NORTH);
            if (inFront(thing.minZ - block.maxZ)) sides.add(Side.SOUTH);
        }
        if (alongY && alongZ) {
            if (inFront(block.minX - thing.maxX)) sides.add(Side.WEST);
            if (inFront(thing.minX - block.maxX)) sides.add(Side.EAST);
        }
        return sides;
    }

    private static boolean overlap(double min, double max, double otherMin, double otherMax) {
        return max > otherMin + EPSILON && min < otherMax - EPSILON;
    }

    private static boolean inFront(double gap) {
        return gap >= -EPSILON && gap <= REACH;
    }
}
