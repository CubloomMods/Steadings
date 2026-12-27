package com.steadings.features.landmark.game.handlers;

import static com.steadings.core.constants.Constants.Log.LOG;

import com.steadings.core.constants.Enums.LandmarkEventKind;
import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;
import com.steadings.features.landmark.domain.entities.LandmarkEventEntity;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.landmark.domain.queues.PendingEventQueue;
import com.steadings.shared.game.mappers.PlayerMapper;
import com.steadings.shared.game.services.DimensionService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Hands what happens to landmarks to one consumer at the end of the server tick. A durable event
 * with reactions is handed over only once its mark is on disk, so it can be lost but never
 * repeated; without reactions the mark waits for Minecraft's next save.
 */
public final class LandmarkEventHandler implements LandmarkReportHandler {
    /** The events waiting to be delivered. */
    private final PendingEventQueue pending = new PendingEventQueue();

    /**
     * Who is removing an anchor right now; an entry lives only as long as the call that removes the
     * block.
     */
    private final Map<GlobalPos, UUID> removing = new HashMap<>();

    /** Who answers each event. */
    private final BiConsumer<MinecraftServer, LandmarkEventEntity> consumer;

    /** Events that are handed to {@code consumer} on the server thread. */
    public LandmarkEventHandler(BiConsumer<MinecraftServer, LandmarkEventEntity> consumer) {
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

    /** Queues an event for delivery. One published off the server thread is logged and dropped. */
    @Override
    public void publish(MinecraftServer server, LandmarkEventEntity event) {
        if (!server.isSameThread()) {
            LOG.error("Dropped a landmark event published off the server thread: {}", event);
            return;
        }
        pending.add(event);
    }

    /**
     * Takes back a death that has not been delivered: the one who died turned into something else.
     */
    @Override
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
        return removingAnchor(level, pos, PlayerMapper.player(culprit), removal);
    }

    /**
     * As the other, for one who is known only by their id, such as whoever set off what has only
     * now come down.
     */
    @Override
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
        if (!SavedLandmarkRepository.of(level).watches(pos)) anchorLost(level, pos);
    }

    /** Destroys whatever is anchored at a block that no longer holds its anchor, and says so. */
    @Override
    public void anchorLost(ServerLevel level, BlockPos pos) {
        Optional<UUID> player =
                Optional.ofNullable(removing.get(GlobalPos.of(level.dimension(), pos.immutable())));
        for (LandmarkRecordEntity record : SavedLandmarkRepository.of(level).anchorLost(pos)) {
            publish(
                    level.getServer(),
                    new LandmarkEventEntity(
                            LandmarkEventKind.DESTROYED,
                            level.dimension().location().toString(),
                            record.type(),
                            record.startChunk(),
                            Optional.empty(),
                            player,
                            false));
        }
    }

    /** Delivers the events of the tick. */
    private void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        List<LandmarkEventEntity> due =
                pending.take(
                        next -> hasReactions(server, next), dimension -> commit(server, dimension));
        pending.deliver(
                due,
                next -> consumer.accept(server, next),
                (next, failed) -> LOG.error("Could not handle landmark event {}", next, failed));
    }

    /** Whether the landmark an event happened to has rules that could answer it. */
    private static boolean hasReactions(MinecraftServer server, LandmarkEventEntity event) {
        return DimensionService.level(server, event.dimension())
                .flatMap(level ->
                        SavedLandmarkRepository.of(level)
                                .index()
                                .get(event.type(), event.startChunk()))
                .filter(record -> !record.reactions().isEmpty())
                .isPresent();
    }

    /** Writes a dimension's landmark state to disk now, and says whether that worked. */
    private static boolean commit(MinecraftServer server, String dimension) {
        boolean saved =
                DimensionService.level(server, dimension)
                        .filter(level -> SavedLandmarkRepository.of(level).commit())
                        .isPresent();
        if (!saved)
            LOG.error("Landmark state of {} was not saved, so its events are dropped", dimension);
        return saved;
    }

    /** Drops what was not delivered, so it cannot reach the next world. */
    private void stopped() {
        removing.clear();
        int dropped = pending.discard();
        if (dropped > 0)
            LOG.info("Dropped {} undelivered landmark events as the server stopped", dropped);
    }
}
