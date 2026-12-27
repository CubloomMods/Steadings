package com.steadings.features.anchor.game.handlers;

import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.steadings.features.anchor.client.handlers.RealSpotReceiveHandler;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.domain.states.RealSpotState;
import com.steadings.features.anchor.game.payloads.RealSpotsPayload;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Sends players the anchors of the chunks they hold. */
public final class RealSpotSyncHandler {
    /** Raised when the message changes, so that different versions refuse each other. */
    private static final String VERSION = "2";

    /** Carries the real anchors to clients. */
    private static final SimpleChannel CHANNEL =
            NetworkRegistry.newSimpleChannel(
                    ResourceLocation.fromNamespaceAndPath(MOD_ID, "real_anchors"),
                    () -> VERSION,
                    VERSION::equals,
                    VERSION::equals);

    /** Declares the message and clears the server's spots when it stops. */
    public void register(IEventBus modBus, IEventBus gameBus) {
        CHANNEL.messageBuilder(RealSpotsPayload.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RealSpotsPayload::encode)
                .decoder(RealSpotsPayload::decode)
                .consumerMainThread((payload, context) ->
                        DistExecutor.unsafeRunWhenOn(
                                Dist.CLIENT, () -> () -> RealSpotReceiveHandler.received(payload)))
                .add();
        gameBus.addListener((ServerStoppedEvent event) -> RealSpotState.SERVER.clear());
    }

    /** Works the light out again where an anchor's changed. */
    public static void relight(Level level, long pos) {
        level.getChunkSource().getLightEngine().checkBlock(BlockPos.of(pos));
    }

    /** Tells one player the spots of a chunk. */
    public static void tell(
            ServerPlayer player,
            ServerLevel level,
            ChunkPos chunk,
            Map<Long, AnchorSettingsEntity> spots) {
        CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new RealSpotsPayload(level.dimension(), chunk.toLong(), spots));
    }

    /** Tells everyone who sees a chunk its spots. */
    public static void tell(
            ServerLevel level, ChunkPos chunk, Map<Long, AnchorSettingsEntity> spots) {
        LevelChunk watched = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
        if (watched == null) return;
        CHANNEL.send(
                PacketDistributor.TRACKING_CHUNK.with(() -> watched),
                new RealSpotsPayload(level.dimension(), chunk.toLong(), spots));
    }
}
