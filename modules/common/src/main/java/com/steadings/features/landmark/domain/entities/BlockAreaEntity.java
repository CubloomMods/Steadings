package com.steadings.features.landmark.domain.entities;

import static com.steadings.core.constants.Constants.Generation.LAKE_BELOW;
import static com.steadings.core.constants.Constants.Generation.LAKE_HEIGHT;
import static com.steadings.core.constants.Constants.Generation.LAKE_WIDTH;

/** A box of blocks that world generation may change. */
public record BlockAreaEntity(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    /** One block. */
    public static BlockAreaEntity block(int x, int y, int z) {
        return new BlockAreaEntity(x, y, z, x, y, z);
    }

    /** The blocks Minecraft's lake feature may change, worked out from where it is asked. */
    public static BlockAreaEntity lake(int x, int y, int z) {
        int bottom = y - LAKE_BELOW;
        return new BlockAreaEntity(
                x, bottom, z, x + LAKE_WIDTH - 1, bottom + LAKE_HEIGHT - 1, z + LAKE_WIDTH - 1);
    }

    /** Whether the area would reach a box of blocks, or come within a margin of it. */
    public boolean reaches(int fromX, int fromY, int fromZ, int toX, int toY, int toZ, int margin) {
        return fromX <= maxX + margin
                && toX >= minX - margin
                && fromZ <= maxZ + margin
                && toZ >= minZ - margin
                && fromY <= maxY + margin
                && toY >= minY - margin;
    }
}
