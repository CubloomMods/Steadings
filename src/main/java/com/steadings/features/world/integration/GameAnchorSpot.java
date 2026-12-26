package com.steadings.features.world.integration;

import com.steadings.features.anchor.integration.AnchorInspector;
import com.steadings.features.instance.LandmarkSavedData;
import com.steadings.features.instance.RealAnchor;
import com.steadings.features.world.usecases.AnchorSpot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The game's side of one real anchor's place. */
final class GameAnchorSpot implements AnchorSpot {
    private final RealAnchors anchors;
    private final ServerLevel level;
    private final LandmarkSavedData data;
    private final BlockPos pos;
    private final RealAnchor real;

    /** The place of one real anchor, watched by these anchors. */
    GameAnchorSpot(
            RealAnchors anchors,
            ServerLevel level,
            LandmarkSavedData data,
            BlockPos pos,
            RealAnchor real) {
        this.anchors = anchors;
        this.level = level;
        this.data = data;
        this.pos = pos;
        this.real = real;
    }

    @Override
    public String block() {
        return RealAnchors.id(level.getBlockState(pos));
    }

    @Override
    public boolean place(String state) {
        return AnchorInspector.block(state)
                .map(block ->
                        level.setBlock(pos, block, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE))
                .orElse(false);
    }

    @Override
    public boolean movingPiston() {
        return level.getBlockState(pos).is(Blocks.MOVING_PISTON);
    }

    @Override
    public void touch() {
        RealAnchors.touch(level, pos, real);
    }

    @Override
    public void changed() {
        data.setDirty();
    }

    @Override
    public void lost() {
        anchors.lost(
                level,
                pos,
                anchors.culprit(level, pos).or(() -> anchors.underminer(level, pos)).orElse(null));
    }
}
