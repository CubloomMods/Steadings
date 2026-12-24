package com.steadings.anchor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/** What gravity does to a sand, gravel or concrete powder disguise. It is the anchor that falls, a block at a time. */
public final class DisguiseFall {
    private static final String POWDER = "_powder";

    private DisguiseFall() {}

    public static boolean falls(BlockState disguise) {
        return disguise.getBlock() instanceof FallingBlock
                && BuiltInRegistries.BLOCK.getKey(disguise.getBlock()).getNamespace().equals("minecraft");
    }

    /** Whether an anchor passing for this block may have got where it is by falling: powder that set on the way is concrete now. */
    public static boolean mayHaveFallen(BlockState disguise) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(disguise.getBlock());
        return falls(disguise) || id.getNamespace().equals("minecraft") && id.getPath().endsWith("_concrete");
    }

    /** The concrete that powder next to water sets into. */
    static Optional<BlockState> set(BlockState disguise, ServerLevel level, BlockPos pos) {
        if (!(disguise.getBlock() instanceof ConcretePowderBlock) || !falls(disguise)) return Optional.empty();
        boolean wet = Direction.stream().filter(side -> side != Direction.DOWN)
                .anyMatch(side -> level.getFluidState(pos.relative(side)).is(FluidTags.WATER));
        if (!wet) return Optional.empty();
        String powder = BuiltInRegistries.BLOCK.getKey(disguise.getBlock()).getPath();
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.withDefaultNamespace(powder.replace(POWDER, "")))
                .map(Block::defaultBlockState);
    }
}
