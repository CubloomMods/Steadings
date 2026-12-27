package com.steadings.features.landmark.game.services;

import com.steadings.features.landmark.domain.entities.ClearEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Empties what a landmark file asks to have emptied around a building just placed. */
public final class ClearingService {
    /** No instances: only static members. */
    private ClearingService() {}

    /**
     * Above and below the building, and in a ring around it from one block over the floor, in the
     * part that may be written now. Columns of other landmarks, fluids and what holds them are
     * left.
     */
    public static void clear(
            WorldGenLevel level,
            BoundingBox building,
            BoundingBox writable,
            ClearEntity clear,
            List<BoundingBox> others) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int ring = clear.sides();
        for (int x = Math.max(building.minX() - ring, writable.minX());
                x <= Math.min(building.maxX() + ring, writable.maxX());
                x++) {
            for (int z = Math.max(building.minZ() - ring, writable.minZ());
                    z <= Math.min(building.maxZ() + ring, writable.maxZ());
                    z++) {
                if (covered(others, x, z)) continue;
                if (x >= building.minX()
                        && x <= building.maxX()
                        && z >= building.minZ()
                        && z <= building.maxZ()) {
                    empty(
                            level,
                            pos.set(x, 0, z),
                            building.maxY() + 1,
                            building.maxY() + clear.above());
                    empty(
                            level,
                            pos.set(x, 0, z),
                            building.minY() - clear.below(),
                            building.minY() - 1);
                } else {
                    // The ground at floor level stays, so that a doorway is still level.
                    empty(
                            level,
                            pos.set(x, 0, z),
                            building.minY() + 1,
                            building.maxY() + clear.above());
                }
            }
        }
    }

    /** Empties one column between two heights, both included, inside the world. */
    private static void empty(WorldGenLevel level, BlockPos.MutableBlockPos pos, int from, int to) {
        int top = Math.min(to, level.getMaxBuildHeight() - 1);
        for (int y = Math.max(from, level.getMinBuildHeight()); y <= top; y++) {
            if (!level.isEmptyBlock(pos.setY(y)) && !holdsFluid(level, pos)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Whether another landmark stands on the column. */
    private static boolean covered(List<BoundingBox> others, int x, int z) {
        return others.stream()
                .anyMatch(box ->
                        x >= box.minX() && x <= box.maxX() && z >= box.minZ() && z <= box.maxZ());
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
