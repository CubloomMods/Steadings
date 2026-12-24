package com.steadings.features.loot;

import net.minecraft.core.BlockPos;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Which blocks can hold a loot table. A hopper is left out: it looks into itself as it ticks, which
 * fills it with nobody there, and then moves the loot on. So is a crafter: it never fills its table
 * when read, so breaking it unopened loses the loot.
 */
public final class LootContainers {
    private LootContainers() {}

    /** Whether this block can be given a loot table. Hoppers and crafters are refused. */
    public static boolean takesLoot(BlockState state) {
        if (!(state.getBlock() instanceof EntityBlock block)) return false;
        var entity = block.newBlockEntity(BlockPos.ZERO, state);
        return entity instanceof RandomizableContainer
                && !(entity instanceof HopperBlockEntity)
                && !(entity instanceof CrafterBlockEntity);
    }
}
