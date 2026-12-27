package com.steadings.features.anchor.game.services;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a mined anchor drops, for the mixins to ask. Forge 1.20.1 has no event for a block's drops.
 */
public final class RealDropsService {
    /** Rolls an anchor's own loot table; empty leaves the block's drops. */
    public interface Source {
        /** The stacks that replace the drops of what was at a position. */
        Optional<List<ItemStack>> spoils(
                ServerLevel level, BlockPos pos, BlockState state, ItemStack tool, Entity breaker);

        /** Whether an anchor with a loot table of its own is at a position. */
        boolean replaces(ServerLevel level, BlockPos pos);
    }

    /** Set once, when the mod registers. */
    private static Source source;

    /** No instances: only static members. */
    private RealDropsService() {}

    /** Says who knows the anchors. */
    public static void use(Source anchors) {
        source = anchors;
    }

    /** The stacks that replace a block's drops, or empty. */
    public static Optional<List<ItemStack>> spoils(
            ServerLevel level, BlockPos pos, BlockState state, ItemStack tool, Entity breaker) {
        return source == null ? Optional.empty() : source.spoils(level, pos, state, tool, breaker);
    }

    /** Whether the block's own drops and experience are replaced. */
    public static boolean replaces(ServerLevel level, BlockPos pos) {
        return source != null && source.replaces(level, pos);
    }
}
