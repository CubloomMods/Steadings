package com.steadings.features.loot.game.calculators;

import static com.steadings.core.constants.Constants.Log.LOG;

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
public final class LootContainerCalculator {
    /** No instances: only static members. */
    private LootContainerCalculator() {}

    /** Whether this block can be given a loot table. Hoppers and crafters are refused. */
    public static boolean takesLoot(BlockState state) {
        if (!(state.getBlock() instanceof EntityBlock block)) return false;
        try {
            var entity = block.newBlockEntity(BlockPos.ZERO, state);
            return entity instanceof RandomizableContainer
                    && !(entity instanceof HopperBlockEntity)
                    && !(entity instanceof CrafterBlockEntity);
        } catch (RuntimeException broken) {
            // Another mod's block must not stop world generation.
            LOG.error("Could not look inside {}, so it gets no loot", state, broken);
            return false;
        }
    }
}
