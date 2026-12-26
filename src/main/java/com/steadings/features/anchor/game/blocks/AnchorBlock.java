package com.steadings.features.anchor.game.blocks;

import com.steadings.features.anchor.game.handlers.AnchorRemovalHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * The block a creator puts in a template to mark the anchor; a named "block" replaces it. Without
 * settings it stays, and any removal destroys the landmark: Minecraft calls onRemove for every
 * block change of a loaded chunk, though not in world generation and without saying who did it.
 */
public final class AnchorBlock extends Block {
    /** Told when an anchor block is removed. */
    private final AnchorRemovalHandler events;

    /** An anchor block that reports its removal to the given events. */
    public AnchorBlock(Properties properties, AnchorRemovalHandler events) {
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
