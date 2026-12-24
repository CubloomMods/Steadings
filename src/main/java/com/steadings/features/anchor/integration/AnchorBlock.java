package com.steadings.features.anchor.integration;

import com.steadings.features.event.LandmarkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * The block a creator puts in a template to mark the anchor. A landmark that names a "block" has
 * that block placed there instead, and this one is never seen. Without settings it stays, and
 * losing it destroys the landmark: Minecraft calls onRemove for every change of a loaded chunk's
 * block (player, explosion, mob, command), so no block events and no scanning are needed. World
 * generation does not call it. onRemove does not say who did it, so the two removals that can name
 * a player say so around it.
 */
public final class AnchorBlock extends Block {
    private final LandmarkEvents events;

    /** An anchor block that reports its removal to the given events. */
    public AnchorBlock(Properties properties, LandmarkEvents events) {
        super(properties);
        this.events = events;
    }

    @Override
    public boolean onDestroyedByPlayer(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            boolean willHarvest,
            FluidState fluid) {
        if (!(level instanceof ServerLevel server))
            return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        return events.removingAnchor(
                server,
                pos,
                player,
                () -> super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid));
    }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        if (!(level instanceof ServerLevel server)) {
            super.onBlockExploded(state, level, pos, explosion);
            return;
        }
        events.removingAnchor(
                server,
                pos,
                explosion.getIndirectSourceEntity(),
                () -> {
                    super.onBlockExploded(state, level, pos, explosion);
                    return null;
                });
    }

    @Override
    protected void onRemove(
            BlockState state,
            Level level,
            BlockPos pos,
            BlockState newState,
            boolean movedByPiston) {
        if (level instanceof ServerLevel server && !newState.is(this))
            events.anchorBlockRemoved(server, pos);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
