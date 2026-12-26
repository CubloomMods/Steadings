package com.steadings.features.anchor.game.handlers;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/** What the anchor block tells when it is removed. */
public interface AnchorRemovalHandler {
    /**
     * Runs a removal of the block at a position, naming who is responsible should it turn out to be
     * a landmark's anchor.
     */
    <T> T removingAnchor(ServerLevel level, BlockPos pos, Entity culprit, Supplier<T> removal);

    /** The anchor block itself is gone, however that happened. */
    void anchorBlockRemoved(ServerLevel level, BlockPos pos);
}
