package com.steadings.features.world.integration;

import com.steadings.Steadings;
import com.steadings.core.constants.Enums.LandmarkEventKind;
import com.steadings.features.anchor.integration.AnchorRemovals;
import com.steadings.features.event.LandmarkEvent;
import com.steadings.features.instance.LandmarkRecord;
import com.steadings.features.instance.LandmarkSavedData;
import com.steadings.features.world.domain.PendingEvents;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Takes what happens to landmarks and hands it to one consumer at the end of the server tick,
 * outside the game code that noticed it. A durable event of a landmark with reactions is handed
 * over only after the state that stops it from happening again is on disk; one that nothing answers
 * waits for Minecraft's next save. That state and whatever the consumer changes are not saved in
 * one transaction, so an event can be lost, but a saved one is not produced again.
 */
public final class LandmarkEvents implements AnchorRemovals {
    private final PendingEvents pending = new PendingEvents();

    /**
     * Who is removing an anchor right now; an entry lives only as long as the call that removes the
     * block.
     */
    private final Map<GlobalPos, UUID> removing = new HashMap<>();

    private final BiConsumer<MinecraftServer, LandmarkEvent> consumer;

    /** Events that are handed to {@code consumer} on the server thread. */
    public LandmarkEvents(BiConsumer<MinecraftServer, LandmarkEvent> consumer) {
        this.consumer = consumer;
    }

    /**
     * Register after whatever publishes on a server tick, so that its events leave in the same
     * tick.
     */
    public void register(IEventBus bus) {
        bus.addListener(this::tick);
        bus.addListener((ServerStoppedEvent event) -> stopped());
    }

    /**
     * The player an entity stands for: a real one. A fake player is a machine and nobody is
     * responsible through it.
     */
    public static Optional<UUID> player(Entity entity) {
        return entity instanceof ServerPlayer player && !(player instanceof FakePlayer)
                ? Optional.of(player.getUUID())
                : Optional.empty();
    }

    /** Queues an event for delivery. One published off the server thread is logged and dropped. */
    public void publish(MinecraftServer server, LandmarkEvent event) {
        if (!server.isSameThread()) {
            Steadings.LOG.error(
                    "Dropped a landmark event published off the server thread: {}", event);
            return;
        }
        pending.add(event);
    }

    /**
     * Takes back a death that has not been delivered: the one who died turned into something else.
     */
    public void withdrawDeath(UUID entity) {
        pending.withdrawDeath(entity);
    }

    /**
     * Runs a removal of the block at a position, naming who is responsible should it turn out to be
     * a landmark's anchor.
     */
    @Override
    public <T> T removingAnchor(
            ServerLevel level, BlockPos pos, Entity culprit, Supplier<T> removal) {
        return removingAnchor(level, pos, player(culprit), removal);
    }

    /**
     * As the other, for one who is known only by their id, such as whoever set off what has only
     * now come down.
     */
    public <T> T removingAnchor(
            ServerLevel level, BlockPos pos, Optional<UUID> player, Supplier<T> removal) {
        GlobalPos at = GlobalPos.of(level.dimension(), pos.immutable());
        player.ifPresent(id -> removing.put(at, id));
        try {
            return removal.get();
        } finally {
            removing.remove(at);
        }
    }

    /**
     * The anchor block itself is gone. That destroys what it anchors, except where the landmark has
     * settings on it: that anchor is looked after like any block it names.
     */
    @Override
    public void anchorBlockRemoved(ServerLevel level, BlockPos pos) {
        if (!LandmarkSavedData.of(level).watches(pos)) anchorLost(level, pos);
    }

    /** Destroys whatever is anchored at a block that no longer holds its anchor, and says so. */
    public void anchorLost(ServerLevel level, BlockPos pos) {
        Optional<UUID> player =
                Optional.ofNullable(removing.get(GlobalPos.of(level.dimension(), pos.immutable())));
        for (LandmarkRecord record : LandmarkSavedData.of(level).anchorLost(pos)) {
            publish(
                    level.getServer(),
                    new LandmarkEvent(
                            LandmarkEventKind.DESTROYED,
                            level.dimension().location().toString(),
                            record.type(),
                            record.startChunk(),
                            Optional.empty(),
                            player,
                            false));
        }
    }

    private void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        List<LandmarkEvent> due =
                pending.take(
                        next -> hasReactions(server, next), dimension -> commit(server, dimension));
        pending.deliver(
                due,
                next -> consumer.accept(server, next),
                (next, failed) ->
                        Steadings.LOG.error("Could not handle landmark event {}", next, failed));
    }

    /** Whether the landmark an event happened to has rules that could answer it. */
    private static boolean hasReactions(MinecraftServer server, LandmarkEvent event) {
        return level(server, event.dimension())
                .flatMap(level ->
                        LandmarkSavedData.of(level).index().get(event.type(), event.startChunk()))
                .filter(record -> !record.reactions().isEmpty())
                .isPresent();
    }

    /** Finds the loaded dimension with an id, if the server has it. */
    private static Optional<ServerLevel> level(MinecraftServer server, String dimension) {
        return Optional.ofNullable(
                server.getLevel(
                        ResourceKey.create(
                                Registries.DIMENSION, ResourceLocation.parse(dimension))));
    }

    /** Writes a dimension's landmark state to disk now, and says whether that worked. */
    private static boolean commit(MinecraftServer server, String dimension) {
        boolean saved =
                level(server, dimension)
                        .filter(level -> LandmarkSavedData.of(level).commit(level))
                        .isPresent();
        if (!saved)
            Steadings.LOG.error(
                    "Landmark state of {} was not saved, so its events are dropped", dimension);
        return saved;
    }

    /** Drops what was not delivered, so it cannot reach the next world. */
    private void stopped() {
        removing.clear();
        int dropped = pending.discard();
        if (dropped > 0)
            Steadings.LOG.info(
                    "Dropped {} undelivered landmark events as the server stopped", dropped);
    }
}
