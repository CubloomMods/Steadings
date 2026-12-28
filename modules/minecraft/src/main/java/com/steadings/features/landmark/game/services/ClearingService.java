package com.steadings.features.landmark.game.services;

import static com.steadings.core.constants.Constants.Generation.SURFACE_LAYERS;

import com.steadings.features.landmark.domain.calculators.SlopeCalculator;
import com.steadings.features.landmark.domain.entities.ClearEntity;
import com.steadings.features.landmark.domain.entities.FootprintEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Empties what a landmark file asks to have emptied around a building just placed. */
public final class ClearingService {
    /** No instances: only static members. */
    private ClearingService() {}

    /**
     * Above and below the building, and around it lowers the ground into a slope that keeps its own
     * top blocks. Other landmarks keep a ledge, and fluids and what holds them are left.
     */
    public static void clear(
            WorldGenLevel level,
            BoundingBox building,
            BoundingBox writable,
            ClearEntity clear,
            List<BoundingBox> others) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        FootprintEntity footprint = footprint(building);
        int ring = clear.sides();
        for (int x = Math.max(building.minX() - ring, writable.minX());
                x <= Math.min(building.maxX() + ring, writable.maxX());
                x++) {
            for (int z = Math.max(building.minZ() - ring, writable.minZ());
                    z <= Math.min(building.maxZ() + ring, writable.maxZ());
                    z++) {
                int distance = SlopeCalculator.distance(footprint, x, z);
                if (distance > ring) continue;
                pos.set(x, 0, z);
                if (distance == 0) {
                    if (covered(others, x, z)) continue;
                    empty(level, pos, building.maxY() + 1, building.maxY() + clear.above());
                    empty(level, pos, building.minY() - clear.below(), building.minY() - 1);
                } else {
                    int ceiling =
                            SlopeCalculator.ceiling(
                                    building.minY(),
                                    distance,
                                    SlopeCalculator.wobble(level.getSeed(), x, z));
                    int height = Math.max(ceiling, support(others, x, z));
                    if (kept(others, x, z, height)) continue;
                    lower(level, pos, height);
                }
            }
        }
    }

    /** The ground a box covers. */
    private static FootprintEntity footprint(BoundingBox box) {
        return new FootprintEntity(box.minX(), box.minZ(), box.maxX(), box.maxZ());
    }

    /** The height other landmarks need the ground of a column to keep. */
    private static int support(List<BoundingBox> others, int x, int z) {
        return others.stream()
                .mapToInt(box ->
                        SlopeCalculator.support(
                                box.minY(), SlopeCalculator.distance(footprint(box), x, z)))
                .max()
                .orElse(Integer.MIN_VALUE);
    }

    /** Whether another landmark's building is in the way of lowering a column to a height. */
    private static boolean kept(List<BoundingBox> others, int x, int z, int height) {
        return others.stream()
                .anyMatch(box -> SlopeCalculator.keeps(footprint(box), box.maxY(), x, z, height));
    }

    /** Takes a column down to a height and lays its own top blocks on what is left. */
    private static void lower(WorldGenLevel level, BlockPos.MutableBlockPos pos, int height) {
        // Not the _WG heightmap, which Minecraft stops updating before trees and buildings.
        int highest = level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()) - 1;
        int top = highest;
        while (top > height && tree(level.getBlockState(pos.setY(top)))) top--;
        if (top <= height) return;
        BlockState[] layers = new BlockState[SURFACE_LAYERS];
        for (int down = 0; down < SURFACE_LAYERS; down++) {
            layers[down] = level.getBlockState(pos.setY(top - down));
        }
        empty(level, pos, height + 1, highest + 1);
        // A column still standing higher holds back a fluid, so its surface is left alone.
        if (!level.isEmptyBlock(pos.setY(height + 1))) return;
        for (int down = 0; down < SURFACE_LAYERS; down++) {
            BlockState there = level.getBlockState(pos.setY(height - down));
            // A layer with water or lava in it would pour from the new surface.
            if (there.isAir()
                    || !there.getFluidState().isEmpty()
                    || layers[down].isAir()
                    || !layers[down].getFluidState().isEmpty()) break;
            level.setBlock(pos, layers[down], Block.UPDATE_CLIENTS);
        }
    }

    /** Whether a block is part of a tree rather than the ground. */
    private static boolean tree(BlockState state) {
        return state.isAir() || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES);
    }

    /**
     * Empties one column between two heights, both included, inside the world, from the top down.
     * It stops at the first block holding a fluid, so that everything under it stays as support.
     */
    private static void empty(WorldGenLevel level, BlockPos.MutableBlockPos pos, int from, int to) {
        int bottom = Math.max(from, level.getMinBuildHeight());
        for (int y = Math.min(to, level.getMaxBuildHeight() - 1); y >= bottom; y--) {
            if (level.isEmptyBlock(pos.setY(y))) continue;
            if (holdsFluid(level, pos)) return;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Whether another landmark stands on the column. */
    private static boolean covered(List<BoundingBox> others, int x, int z) {
        return others.stream().anyMatch(box -> SlopeCalculator.distance(footprint(box), x, z) == 0);
    }

    /** Whether the block is a fluid or has one above or beside it, which removing would let in. */
    private static boolean holdsFluid(WorldGenLevel level, BlockPos pos) {
        if (!level.getFluidState(pos).isEmpty()) return true;
        for (Direction side : Direction.values()) {
            if (side != Direction.DOWN && !level.getFluidState(pos.relative(side)).isEmpty())
                return true;
        }
        return false;
    }
}
