package com.steadings.shared.game.mappers;

import com.steadings.shared.domain.entities.PointEntity;
import net.minecraft.core.BlockPos;

/** Turns a block position into its game-free form and back. */
public final class PointMapper {
    /** Holds mappings only. */
    private PointMapper() {}

    /** The game-free form of a block position. */
    public static PointEntity point(BlockPos pos) {
        return new PointEntity(pos.getX(), pos.getY(), pos.getZ());
    }

    /** The game's form of a point. */
    public static BlockPos blockPos(PointEntity point) {
        return new BlockPos(point.x(), point.y(), point.z());
    }
}
