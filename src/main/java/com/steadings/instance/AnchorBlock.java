package com.steadings.instance;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The block a creator puts in a template: losing it destroys the landmark. Minecraft calls onRemove for every change of a loaded
 * chunk's block (player, explosion, mob, command), so no block events and no scanning are needed. World generation does not call it.
 */
public final class AnchorBlock extends Block {
    public AnchorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel server && !newState.is(this)) LandmarkSavedData.of(server).anchorLost(pos);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
