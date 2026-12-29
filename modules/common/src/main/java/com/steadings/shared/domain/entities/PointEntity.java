package com.steadings.shared.domain.entities;

import static com.steadings.core.constants.Constants.Point.HASH_FIRST_MIX;
import static com.steadings.core.constants.Constants.Point.HASH_SECOND_MIX;
import static com.steadings.core.constants.Constants.Point.HASH_STEP;

/**
 * A block position without game classes, so that landmark state can be tested without Minecraft.
 */
public record PointEntity(int x, int y, int z) {
    // A record's own hash is nearly the same for neighbouring blocks, which makes a map of a large
    // template's positions take minutes to build.
    @Override
    public int hashCode() {
        long hash = (x * HASH_STEP + y) * HASH_STEP + z;
        hash = (hash ^ (hash >>> 30)) * HASH_FIRST_MIX;
        hash = (hash ^ (hash >>> 27)) * HASH_SECOND_MIX;
        return (int) (hash ^ (hash >>> 31));
    }

    /** The key of the chunk this point is in. */
    public long chunk() {
        return chunkKey(x >> 4, z >> 4);
    }

    /** The same packing as Minecraft's ChunkPos.asLong. */
    public static long chunkKey(int chunkX, int chunkZ) {
        return (chunkX & 0xFFFFFFFFL) | ((chunkZ & 0xFFFFFFFFL) << 32);
    }
}
