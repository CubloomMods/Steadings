package com.steadings.features.lake;

import static com.steadings.core.constants.GenerationConstants.LAKE_BELOW;
import static com.steadings.core.constants.GenerationConstants.LAKE_HEIGHT;
import static com.steadings.core.constants.GenerationConstants.LAKE_MARGIN;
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
    boolean reaches(int fromX, int fromY, int fromZ, int toX, int toY, int toZ) {
        int bottom = y - LAKE_BELOW;
        return fromX <= maxX() + LAKE_MARGIN
                && toX >= minX() - LAKE_MARGIN
                && fromZ <= maxZ() + LAKE_MARGIN
                && toZ >= minZ() - LAKE_MARGIN
                && fromY <= bottom + LAKE_HEIGHT - 1 + LAKE_MARGIN
                && toY >= bottom - LAKE_MARGIN;
    }
}
