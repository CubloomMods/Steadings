package com.steadings.features.anchor.integration;

import com.steadings.features.anchor.domain.AnchorSettings;
import com.steadings.features.anchor.domain.RealSpots;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Tells clients of the spots in the chunks they are sent, one chunk at a time, so that what a
 * player receives depends on what they see and not on how many anchors there are. Nothing is kept
 * of any player.
 */
public final class RealSpotsSync {
    /** Registers the network message and forgets the server's spots when it stops. */
    public void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) ->
                event.registrar("2")
                        .playToClient(
                                RealSpotsPayload.TYPE,
                                RealSpotsPayload.CODEC,
                                RealSpotsSync::received));
        gameBus.addListener((ServerStoppedEvent event) -> RealSpots.SERVER.clear());
    }

    /**
     * Has the light at a position worked out again, which a change of spot does not do by itself.
     */
    public static void relight(Level level, long pos) {
        level.getChunkSource().getLightEngine().checkBlock(BlockPos.of(pos));
    }

    /**
     * Tells one player what is in a chunk they have just been sent, or that there is none in one
     * they no longer have.
     */
    public static void tell(
            ServerPlayer player,
            ServerLevel level,
            ChunkPos chunk,
            Map<Long, AnchorSettings> spots) {
        PacketDistributor.sendToPlayer(
                player, new RealSpotsPayload(level.dimension(), chunk.toLong(), spots));
    }

    /** Tells everyone who has a chunk what is in it now. */
    public static void tell(ServerLevel level, ChunkPos chunk, Map<Long, AnchorSettings> spots) {
        PacketDistributor.sendToPlayersTrackingChunk(
                level, chunk, new RealSpotsPayload(level.dimension(), chunk.toLong(), spots));
    }

    /**
     * What is left of another dimension arrives after the player has gone from it, and is not
     * wanted.
     */
    private static void received(RealSpotsPayload payload, IPayloadContext context) {
        Level level = context.player().level();
        if (level.dimension().equals(payload.dimension()))
            heard(level, new ChunkPos(payload.chunk()), payload.spots());
    }

    private static void heard(Level level, ChunkPos chunk, Map<Long, AnchorSettings> spots) {
        long key = chunk.toLong();
        RealSpots.CLIENT
                .replace(level.dimension(), pos -> ChunkPos.asLong(BlockPos.of(pos)) == key, spots)
                .forEach(pos -> relight(level, pos));
    }
}
