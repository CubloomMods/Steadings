package com.steadings.features.lake;

import static com.steadings.core.constants.GenerationConstants.LAKE_BELOW;
import static com.steadings.core.constants.GenerationConstants.LAKE_HEIGHT;
import static com.steadings.core.constants.GenerationConstants.LAKE_WIDTH;

/** The blocks Minecraft's lake feature may change, worked out from the place it is asked at. */
record LakeArea(int x, int y, int z) {
    int minX() {
        return x;
    }

    int maxX() {
        return x + LAKE_WIDTH - 1;
    }

    int minZ() {
        return z;
    }

    int maxZ() {
        return z + LAKE_WIDTH - 1;
    }

    /** Whether the lake would reach a box of blocks, or come near enough to set it on fire. */
    boolean reaches(int fromX, int fromY, int fromZ, int toX, int toY, int toZ, int margin) {
        int bottom = y - LAKE_BELOW;
        return fromX <= maxX() + margin
                && toX >= minX() - margin
                && fromZ <= maxZ() + margin
                && toZ >= minZ() - margin
                && fromY <= bottom + LAKE_HEIGHT - 1 + margin
                && toY >= bottom - margin;
    }
}
