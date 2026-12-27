package com.steadings.features.anchor.client.handlers;

import com.steadings.features.anchor.domain.states.RealSpotState;
import com.steadings.features.anchor.game.handlers.RealSpotSyncHandler;
import com.steadings.features.anchor.game.payloads.RealSpotsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/** Keeps what the server says about real anchors. */
public final class RealSpotReceiveHandler {
    /** No instances: only static members. */
    private RealSpotReceiveHandler() {}

    /** Replaces the spots of one chunk of the level being played in. */
    public static void received(RealSpotsPayload payload) {
        Level level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().equals(payload.dimension())) return;
        long key = new ChunkPos(payload.chunk()).toLong();
        RealSpotState.CLIENT
                .replace(
                        level.dimension(),
                        pos -> ChunkPos.asLong(BlockPos.of(pos)) == key,
                        payload.spots())
                .forEach(pos -> RealSpotSyncHandler.relight(level, pos));
    }
}
