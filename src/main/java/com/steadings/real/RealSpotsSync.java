package com.steadings.real;

import com.steadings.anchor.AnchorSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Keeps every client told of the spots in the dimension it is in. */
public final class RealSpotsSync {
    private record Told(ResourceKey<Level> dimension, Map<Long, AnchorSettings> spots) {}

    private final Map<UUID, Told> told = new HashMap<>();

    public void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(RealSpotsPayload.TYPE, RealSpotsPayload.CODEC, RealSpotsSync::received));
        gameBus.addListener(this::tick);
        gameBus.addListener((ServerStoppedEvent event) -> {
            told.clear();
            RealSpots.SERVER.clear();
        });
    }

    /** Has the light at a position worked out again, which a change of spot does not do by itself. */
    public static void relight(Level level, long pos) {
        level.getChunkSource().getLightEngine().checkBlock(BlockPos.of(pos));
    }

    private static void received(RealSpotsPayload payload, IPayloadContext context) {
        Level level = context.player().level();
        RealSpots.CLIENT.only(payload.dimension(), payload.spots()).forEach(pos -> relight(level, pos));
    }

    private void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ResourceKey<Level> dimension = player.level().dimension();
            Told now = new Told(dimension, RealSpots.SERVER.in(dimension));
            if (now.equals(told.get(player.getUUID()))) continue;
            told.put(player.getUUID(), now);
            PacketDistributor.sendToPlayer(player, new RealSpotsPayload(now.dimension(), now.spots()));
        }
        told.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
    }
}
