package com.steadings.features.landmark.game.services;

import static com.steadings.core.constants.Constants.Generation.SURFACE_LAYERS;

import com.steadings.core.constants.Enums.FoundationStyle;
import com.steadings.features.landmark.domain.calculators.FoundationCalculator;
import com.steadings.features.landmark.domain.entities.FoundationEntity;
import java.util.List;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Fills the gaps under a building just placed, as its landmark file asks. */
public final class FoundationService {
    /** No instances: only static members. */
    private FoundationService() {}

    /**
     * Under every solid block of the building's bottom layer, in the part of it that may be written
     * now. A column with no ground near enough is left as it is.
     */
    public static void fill(
            WorldGenLevel level,
            BoundingBox building,
            BoundingBox writable,
            FoundationEntity foundation,
            IntBinaryOperator terrain) {
        if (foundation.style() == FoundationStyle.NONE) return;
        List<BlockState> mix =
                foundation.blocks().stream()
                        .map(id -> BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)))
                        .map(Block::defaultBlockState)
                        .toList();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(building.minX(), writable.minX());
                x <= Math.min(building.maxX(), writable.maxX());
                x++) {
            for (int z = Math.max(building.minZ(), writable.minZ());
                    z <= Math.min(building.maxZ(), writable.maxZ());
                    z++) {
                if (open(level.getBlockState(pos.set(x, building.minY(), z)))) continue;
                column(level, pos.set(x, building.minY(), z), foundation, mix, terrain);
            }
        }
    }

    /** Fills the gap under one position. */
    private static void column(
            WorldGenLevel level,
            BlockPos.MutableBlockPos pos,
            FoundationEntity foundation,
            List<BlockState> mix,
            IntBinaryOperator terrain) {
        int x = pos.getX();
        int top = pos.getY();
        int z = pos.getZ();
        int surface = top - terrain.applyAsInt(x, z);
        FoundationCalculator.depth(
                        foundation.depth(),
                        surface,
                        below -> open(level.getBlockState(pos.set(x, top - below, z))))
                .ifPresent(depth -> {
                    if (depth == 0) return;
                    int ground = top - depth - 1;
                    BlockState soil = filling(level.getBlockState(pos.set(x, ground, z)));
                    BlockState under = level.getBlockState(pos.set(x, ground - SURFACE_LAYERS, z));
                    // A cave or water under the ground gives nothing to copy.
                    BlockState rock =
                            open(under) || !under.getFluidState().isEmpty() ? soil : filling(under);
                    for (int below = 1; below <= depth; below++) {
                        BlockState natural =
                                foundation.style() == FoundationStyle.COLUMN
                                                || FoundationCalculator.soil(below)
                                        ? soil
                                        : rock;
                        pos.set(x, top - below, z);
                        // The shelf is laid over too, so the layers run through it.
                        if (!open(level.getBlockState(pos)) && !ground(level.getBlockState(pos)))
                            continue;
                        level.setBlock(
                                pos,
                                mix.isEmpty()
                                        ? natural
                                        : mix.get(
                                                FoundationCalculator.pick(
                                                        level.getSeed(),
                                                        x,
                                                        top - below,
                                                        z,
                                                        mix.size())),
                                Block.UPDATE_CLIENTS);
                    }
                });
    }

    /** Whether a block is the kind of ground a shelf is shaped from. */
    private static boolean ground(BlockState state) {
        return state.is(BlockTags.DIRT)
                || state.is(BlockTags.SAND)
                || state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(Blocks.SANDSTONE)
                || state.is(Blocks.GRAVEL);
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
