package com.steadings.features.landmark.anchor.game.gateways;

import com.steadings.features.anchor.domain.entities.RealAnchorEntity;
import com.steadings.features.anchor.domain.gateways.AnchorSpotGateway;
import com.steadings.features.anchor.game.mappers.AnchorSettingsMapper;
import com.steadings.features.landmark.anchor.game.handlers.RealAnchorHandler;
import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;
import com.steadings.features.landmark.game.handlers.LandmarkEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The game's side of one real anchor's place. */
public final class GameAnchorSpotGateway implements AnchorSpotGateway {
    /** The watcher this place belongs to. */
    private final RealAnchorHandler anchors;

    /** The dimension of the anchor. */
    private final ServerLevel level;

    /** The dimension's landmark state. */
    private final SavedLandmarkRepository data;

    /** Where the anchor is. */
    private final BlockPos pos;

    /** What the landmark records about it. */
    private final RealAnchorEntity real;

    /** The place of one real anchor, watched by these anchors. */
    public GameAnchorSpotGateway(
            RealAnchorHandler anchors,
            ServerLevel level,
            SavedLandmarkRepository data,
            BlockPos pos,
            RealAnchorEntity real) {
        this.anchors = anchors;
        this.level = level;
        this.data = data;
        this.pos = pos;
        this.real = real;
    }

    @Override
    public String block() {
        return RealAnchorHandler.id(level.getBlockState(pos));
    }

    @Override
    public boolean place(String state) {
        return AnchorSettingsMapper.block(state)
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
        RealAnchorHandler.touch(level, pos, real);
    }

    @Override
    public void changed() {
        data.setDirty();
    }

    @Override
    public void lost() {
        anchors.lostTo(
                level,
                pos,
                anchors.culprit(level, pos)
                        .or(() -> anchors.underminer(level, pos))
                        .flatMap(LandmarkEventHandler::player));
    }
}
