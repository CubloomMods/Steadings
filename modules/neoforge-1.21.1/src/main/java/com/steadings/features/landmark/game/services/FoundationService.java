package com.steadings.features.landmark.game.services;

import static com.steadings.core.constants.Constants.Generation.MAX_FOUNDATION;

import com.steadings.features.landmark.domain.calculators.FoundationCalculator;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Fills the gaps under a building just placed with the ground found below them. */
public final class FoundationService {
    /** No instances: only static members. */
    private FoundationService() {}

    /**
     * Under every solid block of the building's bottom layer, in the part of it that may be written
     * now. A column with no ground near enough is left as it is.
     */
    public static void fill(WorldGenLevel level, BoundingBox building, BoundingBox writable) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(building.minX(), writable.minX());
                x <= Math.min(building.maxX(), writable.maxX());
                x++) {
            for (int z = Math.max(building.minZ(), writable.minZ());
                    z <= Math.min(building.maxZ(), writable.maxZ());
                    z++) {
                column(level, pos, x, building.minY(), z);
            }
        }
    }

    /** Fills the gap under one block of the bottom layer. */
    private static void column(
            WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int floor, int z) {
        BlockState above = level.getBlockState(pos.set(x, floor, z));
        if (open(above)) return;
        FoundationCalculator.depth(
                        MAX_FOUNDATION,
                        below -> open(level.getBlockState(pos.set(x, floor - below, z))))
                .ifPresent(depth -> {
                    if (depth == 0) return;
                    BlockState ground =
                            filling(level.getBlockState(pos.set(x, floor - depth - 1, z)));
                    for (int below = 1; below <= depth; below++) {
                        level.setBlock(pos.set(x, floor - below, z), ground, Block.UPDATE_CLIENTS);
                    }
                });
    }

    /** Whether a block leaves a gap: air, water, snow, grass and the like. */
    private static boolean open(BlockState state) {
        return state.canBeReplaced();
    }

    /** What fills a gap above this ground: grass and its like do not grow in the dark. */
    private static BlockState filling(BlockState ground) {
        return ground.is(BlockTags.DIRT) ? Blocks.DIRT.defaultBlockState() : ground;
    }
}
