package com.steadings.features.landmark.generation.domain.entities;

import static com.steadings.core.constants.Constants.Generation.LAKE_BELOW;
import static com.steadings.core.constants.Constants.Generation.LAKE_HEIGHT;
import static com.steadings.core.constants.Constants.Generation.LAKE_WIDTH;

/** The blocks Minecraft's lake feature may change, worked out from the place it is asked at. */
public record LakeAreaEntity(int x, int y, int z) {
    /**
     * The chunk to search for a block's structures, kept next to the chunk being generated, since
     * chunks further away may not be ready to be read.
     */
    public static int searchedChunk(int block, int centreChunk) {
        return Math.clamp(block >> 4, centreChunk - 1, centreChunk + 1);
    }

    /** The westmost block the lake may change. */
    public int minX() {
        return x;
    }

    /** The eastmost block the lake may change. */
    public int maxX() {
        return x + LAKE_WIDTH - 1;
    }

    /** The northmost block the lake may change. */
    public int minZ() {
        return z;
    }

    /** The southmost block the lake may change. */
    public int maxZ() {
        return z + LAKE_WIDTH - 1;
    }

    /** Whether the lake would reach a box of blocks, or come near enough to set it on fire. */
    public boolean reaches(int fromX, int fromY, int fromZ, int toX, int toY, int toZ, int margin) {
        int bottom = y - LAKE_BELOW;
        return fromX <= maxX() + margin
                && toX >= minX() - margin
                && fromZ <= maxZ() + margin
                && toZ >= minZ() - margin
                && fromY <= bottom + LAKE_HEIGHT - 1 + margin
                && toY >= bottom - margin;
    }
}
