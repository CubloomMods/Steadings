package com.steadings.quicksand;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Keeps every client told of the quicksand in the dimension it is in, and keeps landing in it from hurting. */
public final class QuicksandSync {
    private record Told(ResourceKey<Level> dimension, Set<Long> positions) {}

    private final Map<UUID, Told> told = new HashMap<>();

    public void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(QuicksandPayload.TYPE,
                QuicksandPayload.CODEC, (payload, context) -> {
                    QuicksandSpots.CLIENT.only(payload.dimension(), payload.positions());
                }));
        gameBus.addListener(this::tick);
        // Powder snow takes no fall damage, and the block under this one would give it.
        gameBus.addListener((LivingFallEvent event) -> {
            if (Quicksand.anywhere() && (Quicksand.holds(event.getEntity())
                    || Quicksand.at(event.getEntity().level(), event.getEntity().getOnPos()))) {
                event.setCanceled(true);
            }
        });
        gameBus.addListener((ServerStoppedEvent event) -> {
            told.clear();
            QuicksandSpots.SERVER.clear();
        });
    }

    private void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ResourceKey<Level> dimension = player.level().dimension();
            Told now = new Told(dimension, QuicksandSpots.SERVER.in(dimension));
            if (now.equals(told.get(player.getUUID()))) continue;
            told.put(player.getUUID(), now);
            PacketDistributor.sendToPlayer(player, new QuicksandPayload(now.dimension(), now.positions()));
        }
        told.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
    }
}
