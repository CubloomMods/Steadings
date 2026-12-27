package com.steadings.shared.domain.entities;

/**
 * A block position without game classes, so that landmark state can be tested without Minecraft.
 */
public record PointEntity(int x, int y, int z) {
    /** The key of the chunk this point is in. */
    public long chunk() {
        return chunkKey(x >> 4, z >> 4);
    }

    /** The same packing as Minecraft's ChunkPos.asLong. */
    public static long chunkKey(int chunkX, int chunkZ) {
        return (chunkX & 0xFFFFFFFFL) | ((chunkZ & 0xFFFFFFFFL) << 32);
    }
}
