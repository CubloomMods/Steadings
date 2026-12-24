package com.steadings.anchor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChangeOverTimeBlock;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SnowyDirtBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;

import java.util.Optional;

/**
 * What a disguise would turn into over time or by a touch. The block stays the anchor: only the disguise changes, so none of this can
 * destroy the landmark. It follows Minecraft's own rules for a checked list of its blocks, without running their code on the anchor.
 */
final class DisguiseChanges {
    /** Minecraft's odds that copper weathers on a random tick. */
    private static final float WEATHERING_ODDS = 0.05688889F;
    private static final int SPREAD_ATTEMPTS = 4;
    private static final int GRASS_LIGHT = 9;

    private DisguiseChanges() {}

    /** A random tick of the anchor, which may also let a grass or mycelium disguise spread to the dirt around it. */
    static Optional<BlockState> overTime(BlockState disguise, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!BuiltInRegistries.BLOCK.getKey(disguise.getBlock()).getNamespace().equals("minecraft")) return Optional.empty();
        if (spreads(disguise)) return grass(disguise, level, pos, random);
        if (disguise.is(Blocks.DIRT)) return overgrown(level, pos, random);
        if (disguise.is(Blocks.CRIMSON_NYLIUM) || disguise.is(Blocks.WARPED_NYLIUM)) {
            return letsLightIn(disguise, level, pos) ? Optional.empty() : Optional.of(Blocks.NETHERRACK.defaultBlockState());
        }
        if (disguise.getBlock() instanceof RedStoneOreBlock && disguise.getValue(RedStoneOreBlock.LIT)) {
            return Optional.of(disguise.setValue(RedStoneOreBlock.LIT, false));
        }
        if (disguise.getBlock() instanceof ChangeOverTimeBlock<?> weathering && disguise.getBlock() instanceof WeatheringCopper
                && random.nextFloat() < WEATHERING_ODDS) {
            return weathering.getNextState(disguise, level, pos, random);
        }
        return Optional.empty();
    }

    /** Stepped on, hit or used, as redstone ore notices. */
    static Optional<BlockState> touched(BlockState disguise) {
        return disguise.getBlock() instanceof RedStoneOreBlock && !disguise.getValue(RedStoneOreBlock.LIT)
                ? Optional.of(disguise.setValue(RedStoneOreBlock.LIT, true)) : Optional.empty();
    }

    private static boolean spreads(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.MYCELIUM);
    }

    private static Optional<BlockState> grass(BlockState disguise, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!lit(disguise, level, pos)) return Optional.of(Blocks.DIRT.defaultBlockState());
        if (level.isAreaLoaded(pos, 3) && level.getMaxLocalRawBrightness(pos.above()) >= GRASS_LIGHT) {
            BlockState grown = disguise.getBlock().defaultBlockState();
            for (int i = 0; i < SPREAD_ATTEMPTS; i++) {
                BlockPos other = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
                if (level.getBlockState(other).is(Blocks.DIRT) && takes(grown, level, other)) {
                    level.setBlockAndUpdate(other, snowy(grown, level, other));
                }
            }
        }
        return Optional.empty();
    }

    /** A dirt disguise is overgrown as often as real dirt: the same attempts, looked at from the dirt's end. */
    private static Optional<BlockState> overgrown(ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isAreaLoaded(pos, 3)) return Optional.empty();
        for (int i = 0; i < SPREAD_ATTEMPTS; i++) {
            BlockPos source = pos.offset(random.nextInt(3) - 1, 3 - random.nextInt(5), random.nextInt(3) - 1);
            BlockState there = level.getBlockState(source);
            if (spreads(there) && level.getMaxLocalRawBrightness(source.above()) >= GRASS_LIGHT) {
                BlockState grown = there.getBlock().defaultBlockState();
                if (takes(grown, level, pos)) return Optional.of(snowy(grown, level, pos));
            }
        }
        return Optional.empty();
    }

    private static boolean takes(BlockState grown, LevelReader level, BlockPos pos) {
        return lit(grown, level, pos) && !level.getFluidState(pos.above()).is(FluidTags.WATER);
    }

    private static BlockState snowy(BlockState grown, LevelReader level, BlockPos pos) {
        return grown.setValue(SnowyDirtBlock.SNOWY, level.getBlockState(pos.above()).is(Blocks.SNOW));
    }

    /** Whether grass can live there: enough light from above, and not under a full block of fluid. */
    private static boolean lit(BlockState state, LevelReader level, BlockPos pos) {
        BlockState cover = level.getBlockState(pos.above());
        if (cover.is(Blocks.SNOW) && cover.getValue(SnowLayerBlock.LAYERS) == 1) return true;
        return cover.getFluidState().getAmount() != 8 && letsLightIn(state, level, pos);
    }

    /** All that nylium asks: that what covers it does not block all light. */
    private static boolean letsLightIn(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState cover = level.getBlockState(above);
        return LightEngine.getLightBlockInto(level, state, pos, cover, above, Direction.UP, cover.getLightBlock(level, above))
                < level.getMaxLightLevel();
    }
}
