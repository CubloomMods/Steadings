package com.steadings.anchor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AzaleaBlock;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.DeadBushBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FungusBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.NetherSproutsBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.RootsBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a disguise does to the things around it. This is a checked list of Minecraft's blocks: a block's own code is never run on the
 * anchor, since some of it replaces the block where it stands, which would destroy the landmark. A modded disguise gives looks and
 * values only.
 */
final class DisguiseBehaviour {
    private DisguiseBehaviour() {}

    static boolean burns(BlockState disguise) {
        return disguise.is(Blocks.MAGMA_BLOCK);
    }

    static boolean cushionsFalls(BlockState disguise) {
        return disguise.is(Blocks.HAY_BLOCK);
    }

    /**
     * Whether the plant can stand on the disguise. Plants ask for blocks by tag, which the anchor does not have, so what each kind of
     * plant accepts is asked about the disguise here. A plant that is not listed decides for itself.
     */
    static boolean sustains(BlockState disguise, BlockState plant, BlockGetter level, BlockPos soil, Direction facing) {
        if (facing != Direction.UP || !BuiltInRegistries.BLOCK.getKey(disguise.getBlock()).getNamespace().equals("minecraft")) {
            return false;
        }
        Block kind = plant.getBlock();
        boolean dirt = disguise.is(BlockTags.DIRT);
        if (kind instanceof SugarCaneBlock) return (dirt || disguise.is(BlockTags.SAND)) && watered(level, soil);
        if (kind instanceof CactusBlock) return disguise.is(BlockTags.SAND) && !level.getBlockState(soil.above(2)).liquid();
        if (kind instanceof NetherWartBlock) return disguise.is(Blocks.SOUL_SAND);
        if (kind instanceof BambooStalkBlock || kind instanceof BambooSaplingBlock) return disguise.is(BlockTags.BAMBOO_PLANTABLE_ON);
        if (kind instanceof DeadBushBlock) return dirt || disguise.is(BlockTags.DEAD_BUSH_MAY_PLACE_ON);
        if (kind instanceof MushroomBlock) return disguise.is(BlockTags.MUSHROOM_GROW_BLOCK);
        if (kind instanceof FungusBlock || kind instanceof RootsBlock || kind instanceof NetherSproutsBlock) {
            return dirt || disguise.is(BlockTags.NYLIUM) || disguise.is(Blocks.SOUL_SOIL);
        }
        if (kind instanceof AzaleaBlock) return dirt || disguise.is(Blocks.CLAY);
        return dirt && (kind instanceof FlowerBlock || kind instanceof TallGrassBlock || kind instanceof DoublePlantBlock
                || kind instanceof SaplingBlock || kind instanceof SweetBerryBushBlock);
    }

    private static boolean watered(BlockGetter level, BlockPos soil) {
        return Direction.Plane.HORIZONTAL.stream().map(soil::relative).anyMatch(beside ->
                level.getFluidState(beside).is(FluidTags.WATER) || level.getBlockState(beside).is(Blocks.FROSTED_ICE));
    }
}
