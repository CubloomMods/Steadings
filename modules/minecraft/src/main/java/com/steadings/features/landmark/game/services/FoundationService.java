package com.steadings.features.landmark.game.services;

import static com.steadings.core.constants.Constants.Generation.ISLAND_REACH;
import static com.steadings.core.constants.Constants.Generation.SLOPE_REACH;
import static com.steadings.core.constants.Constants.Generation.SURFACE_CLIMB;
import static com.steadings.core.constants.Constants.Generation.SURFACE_LAYERS;

import com.steadings.core.constants.Enums.FoundationStyle;
import com.steadings.features.landmark.domain.calculators.FoundationCalculator;
import com.steadings.features.landmark.domain.calculators.SlopeCalculator;
import com.steadings.features.landmark.domain.entities.DistanceFieldEntity;
import com.steadings.features.landmark.domain.entities.FoundationEntity;
import java.util.List;
import java.util.OptionalInt;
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
     * now. A column with no ground near enough is left as it is, and so is one whose gap another
     * structure stands in.
     */
    public static void fill(
            WorldGenLevel level,
            BoundingBox building,
            BoundingBox writable,
            FoundationEntity foundation,
            IntBinaryOperator terrain,
            List<BoundingBox> others) {
        // An island is not filled down to the ground: island() builds it.
        if (foundation.style() == FoundationStyle.NONE
                || foundation.style() == FoundationStyle.ISLAND) return;
        List<BlockState> mix = mix(foundation);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(building.minX(), writable.minX());
                x <= Math.min(building.maxX(), writable.maxX());
                x++) {
            for (int z = Math.max(building.minZ(), writable.minZ());
                    z <= Math.min(building.maxZ(), writable.maxZ());
                    z++) {
                if (open(level.getBlockState(pos.set(x, building.minY(), z)))) continue;
                column(level, pos.set(x, building.minY(), z), foundation, mix, terrain, others);
            }
        }
    }

    /**
     * Around the building, a slope from under its floor down to the ground, in the part that may be
     * written now. Terrain Minecraft shaped above the slope is taken away, and so is any it left
     * floating further off than the slope reaches. Other structures are left alone.
     */
    public static void slope(
            WorldGenLevel level,
            BoundingBox building,
            DistanceFieldEntity distances,
            BlockPos origin,
            BoundingBox writable,
            FoundationEntity foundation,
            IntBinaryOperator terrain,
            List<BoundingBox> others) {
        // Around an island nothing slopes: only what Minecraft left floating is taken away.
        boolean island = foundation.style() == FoundationStyle.ISLAND;
        if (!island && (foundation.style() != FoundationStyle.NATURAL || foundation.slope() == 0))
            return;
        // With no floor to go by, everything around would count as far from one.
        if (distances.isEmpty()) return;
        List<BlockState> mix = mix(foundation);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int floor = building.minY();
        for (int x = Math.max(building.minX() - SLOPE_REACH, writable.minX());
                x <= Math.min(building.maxX() + SLOPE_REACH, writable.maxX());
                x++) {
            for (int z = Math.max(building.minZ() - SLOPE_REACH, writable.minZ());
                    z <= Math.min(building.maxZ() + SLOPE_REACH, writable.maxZ());
                    z++) {
                OptionalInt distance = distances.at(x - origin.getX(), z - origin.getZ());
                if (distance.isEmpty() || island && distance.getAsInt() != 0) {
                    int top = ground(level, x, z, floor, terrain);
                    if (!taken(others, x, z, top, floor)) ledge(level, pos.set(x, top, z), floor);
                    continue;
                }
                if (distance.getAsInt() == 0) continue;
                int surface = floor - ground(level, x, z, floor, terrain);
                int columnX = x;
                int columnZ = z;
                OptionalInt depth =
                        FoundationCalculator.depth(
                                foundation.depth(),
                                surface,
                                below ->
                                        open(
                                                level.getBlockState(
                                                        pos.set(columnX, floor - below, columnZ))));
                if (depth.isEmpty()) continue;
                int ground = floor - depth.getAsInt() - 1;
                int top =
                        FoundationCalculator.slopeTop(
                                floor,
                                distance.getAsInt(),
                                foundation.slope(),
                                SlopeCalculator.wobble(level.getSeed(), x, z));
                if (top <= ground || taken(others, x, z, ground, floor)) continue;
                slopeColumn(level, pos.set(x, ground, z), top, floor, mix);
            }
        }
    }

    /** The y of the natural ground's top block in a column, from an estimate of it. */
    private static int ground(
            WorldGenLevel level, int x, int z, int floor, IntBinaryOperator terrain) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        return FoundationCalculator.surface(
                terrain.applyAsInt(x, z),
                floor,
                SURFACE_CLIMB,
                y -> open(level.getBlockState(pos.set(x, y, z))));
    }

    /**
     * Takes away the ground hanging over a gap, between the ground under a position and a floor.
     */
    private static void ledge(WorldGenLevel level, BlockPos.MutableBlockPos pos, int floor) {
        int x = pos.getX();
        int z = pos.getZ();
        OptionalInt gap =
                FoundationCalculator.gap(
                        pos.getY(), floor, y -> open(level.getBlockState(pos.set(x, y, z))));
        if (gap.isEmpty()) return;
        for (int y = gap.getAsInt() + 1; y < floor; y++) {
            if (ground(level.getBlockState(pos.set(x, y, z))))
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Under a building, in the part that may be written now, natural ground of a set thickness with
     * a rough underside, and nothing floating below it. Where the ground is nearer, it joins it.
     */
    public static void island(
            WorldGenLevel level,
            BoundingBox building,
            DistanceFieldEntity inward,
            BlockPos origin,
            BoundingBox writable,
            FoundationEntity foundation,
            IntBinaryOperator terrain,
            List<BoundingBox> others) {
        List<BlockState> mix = mix(foundation);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int floor = building.minY();
        for (int x = Math.max(building.minX(), writable.minX());
                x <= Math.min(building.maxX(), writable.maxX());
                x++) {
            for (int z = Math.max(building.minZ(), writable.minZ());
                    z <= Math.min(building.maxZ(), writable.maxZ());
                    z++) {
                if (open(level.getBlockState(pos.set(x, floor, z)))) continue;
                int thickness =
                        FoundationCalculator.islandThickness(
                                inward.at(x - origin.getX(), z - origin.getZ())
                                        .orElse(ISLAND_REACH),
                                foundation.depth(),
                                SlopeCalculator.wobble(level.getSeed(), x, z));
                if (taken(others, x, z, floor - thickness, floor - 1)) continue;
                int under = ground(level, x, z, floor, terrain);
                BlockState surface = level.getBlockState(pos.set(x, under, z));
                BlockState soil =
                        open(surface) ? Blocks.DIRT.defaultBlockState() : filling(surface);
                BlockState rock = rock(level, pos.set(x, under - SURFACE_LAYERS, z), soil);
                for (int below = 1; below <= thickness; below++) {
                    BlockState there = level.getBlockState(pos.set(x, floor - below, z));
                    if (!open(there) && !ground(there)) continue;
                    BlockState natural = FoundationCalculator.soil(below) ? soil : rock;
                    level.setBlock(pos, chosen(level, pos, natural, mix), Block.UPDATE_CLIENTS);
                }
                ledge(level, pos.set(x, under, z), floor - thickness);
            }
        }
    }

    /** One column of a slope, from the ground under a position up to its top. */
    private static void slopeColumn(
            WorldGenLevel level,
            BlockPos.MutableBlockPos pos,
            int top,
            int floor,
            List<BlockState> mix) {
        int x = pos.getX();
        int ground = pos.getY();
        int z = pos.getZ();
        BlockState surface = level.getBlockState(pos);
        BlockState soil = filling(surface);
        BlockState rock = rock(level, pos.set(x, ground - SURFACE_LAYERS, z), soil);
        for (int y = floor - 1; y > ground; y--) {
            BlockState there = level.getBlockState(pos.set(x, y, z));
            if (!open(there) && !ground(there)) continue;
            if (y > top) {
                if (!open(there))
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                continue;
            }
            // Only the top of the slope sees the sky, so only it keeps its grass.
            BlockState natural =
                    y == top ? surface : FoundationCalculator.soil(top - y) ? soil : rock;
            level.setBlock(pos, chosen(level, pos, natural, mix), Block.UPDATE_CLIENTS);
        }
    }

    /** The blocks of a foundation's own mix. */
    private static List<BlockState> mix(FoundationEntity foundation) {
        return foundation.blocks().stream()
                .map(id -> BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)))
                .map(Block::defaultBlockState)
                .toList();
    }

    /** The mix's block for a position, or the natural one when there is no mix. */
    private static BlockState chosen(
            WorldGenLevel level, BlockPos pos, BlockState natural, List<BlockState> mix) {
        if (mix.isEmpty()) return natural;
        return mix.get(
                FoundationCalculator.pick(
                        level.getSeed(), pos.getX(), pos.getY(), pos.getZ(), mix.size()));
    }

    /**
     * What the rock under some soil is, or the soil where a cave or water gives nothing to copy.
     */
    private static BlockState rock(WorldGenLevel level, BlockPos pos, BlockState soil) {
        BlockState under = level.getBlockState(pos);
        return open(under) || !under.getFluidState().isEmpty() ? soil : filling(under);
    }

    /** Whether another structure stands in a column between two heights. */
    private static boolean taken(List<BoundingBox> others, int x, int z, int from, int to) {
        return others.stream()
                .anyMatch(box ->
                        x >= box.minX()
                                && x <= box.maxX()
                                && z >= box.minZ()
                                && z <= box.maxZ()
                                && from <= box.maxY()
                                && to >= box.minY());
    }

    /** Fills the gap under one position. */
    private static void column(
            WorldGenLevel level,
            BlockPos.MutableBlockPos pos,
            FoundationEntity foundation,
            List<BlockState> mix,
            IntBinaryOperator terrain,
            List<BoundingBox> others) {
        int x = pos.getX();
        int top = pos.getY();
        int z = pos.getZ();
        int surface = top - ground(level, x, z, top, terrain);
        FoundationCalculator.depth(
                        foundation.depth(),
                        surface,
                        below -> open(level.getBlockState(pos.set(x, top - below, z))))
                .ifPresent(depth -> {
                    if (depth == 0) return;
                    int ground = top - depth - 1;
                    if (taken(others, x, z, ground + 1, top - 1)) return;
                    BlockState soil = filling(level.getBlockState(pos.set(x, ground, z)));
                    BlockState rock = rock(level, pos.set(x, ground - SURFACE_LAYERS, z), soil);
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
                        level.setBlock(pos, chosen(level, pos, natural, mix), Block.UPDATE_CLIENTS);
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
