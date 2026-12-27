package com.steadings.features.landmark.reaction.game.calculators;

import com.steadings.shared.domain.entities.PointEntity;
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
public final class SpawnSpotCalculator {

    /** The block the search starts from. */
    private final BlockPos centre;

    /** Offsets from the centre, in the order tried. */
    private final List<PointEntity> order;

    /** The places around a centre where a reinforcement may appear. */
    public SpawnSpotCalculator(BlockPos centre, List<PointEntity> order) {
        this.centre = centre;
        this.order = order;
    }

    /**
     * A spot where this entity would not overlap one already planned. Reads only loaded chunks.
     *
     * @param planned the room taken by those not yet in the world, which the world cannot be asked
     *     about; this one's is added
     */
    public Optional<BlockPos> take(ServerLevel level, Entity entity, List<AABB> planned) {
        for (PointEntity offset : order) {
            BlockPos pos = centre.offset(offset.x(), offset.y(), offset.z());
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
