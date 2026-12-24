package com.steadings.anchor;

import com.steadings.event.LandmarkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * The block a creator puts in a template: losing it destroys the landmark. Minecraft calls onRemove for every change of a loaded
 * chunk's block (player, explosion, mob, command), so no block events and no scanning are needed. World generation does not call it.
 * onRemove does not say who did it, so the two removals that can name a player say so around it. Its block entity holds how it is
 * disguised.
 */
public final class AnchorBlock extends Block implements EntityBlock {
    private final LandmarkEvents events;

    public AnchorBlock(Properties properties, LandmarkEvents events) {
        super(properties);
        this.events = events;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AnchorBlockEntity(pos, state);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        if (!(level instanceof ServerLevel server)) return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        return events.removingAnchor(server, pos, player,
                () -> super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid));
    }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        if (!(level instanceof ServerLevel server)) {
            super.onBlockExploded(state, level, pos, explosion);
            return;
        }
        events.removingAnchor(server, pos, explosion.getIndirectSourceEntity(), () -> {
            super.onBlockExploded(state, level, pos, explosion);
            return null;
        });
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel server && !newState.is(this)) events.anchorLost(server, pos);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
