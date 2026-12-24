package com.steadings.features.reaction.integration;

import static com.steadings.core.constants.ReactionConstants.SPAWN_HEIGHT;
import static com.steadings.core.constants.ReactionConstants.SPAWN_REACH;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

/**
 * Free standing room near a point, nearest first: solid ground below, no block or liquid in the
 * way, in a ticking chunk.
 */
final class SpawnSpots {

    private final List<BlockPos> candidates = new ArrayList<>();

    /** The places around a centre where a reinforcement may appear. */
    SpawnSpots(BlockPos centre) {
        for (int x = -SPAWN_REACH; x <= SPAWN_REACH; x++) {
            for (int y = -SPAWN_HEIGHT; y <= SPAWN_HEIGHT; y++) {
                for (int z = -SPAWN_REACH; z <= SPAWN_REACH; z++)
                    candidates.add(centre.offset(x, y, z));
            }
        }
        candidates.sort(Comparator.comparingDouble((BlockPos pos) -> pos.distSqr(centre)));
    }

    /**
     * A spot where this entity would not overlap one already planned. Reads only loaded chunks.
     *
     * @param planned the room taken by those not yet in the world, which the world cannot be asked
     *     about; this one's is added
     */
    Optional<BlockPos> take(ServerLevel level, Entity entity, List<AABB> planned) {
        for (BlockPos pos : candidates) {
            if (!level.isPositionEntityTicking(pos)) continue;
            AABB box =
                    entity.getDimensions(entity.getPose())
                            .makeBoundingBox(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            if (planned.stream().noneMatch(box::intersects)
                    && level.noCollision(box)
                    && !level.containsAnyLiquid(box)
                    && !level.getBlockState(pos.below())
                            .getCollisionShape(level, pos.below())
                            .isEmpty()) {
                planned.add(box);
                return Optional.of(pos);
            }
        }
        return Optional.empty();
    }
}
