package com.steadings.features.tools.game.handlers;

import com.steadings.features.tools.data.datasources.LocateConfigDataSource;
import com.steadings.features.tools.data.repositories.LocateResultRepository;
import com.steadings.features.tools.domain.states.LocateBudgetState;
import com.steadings.features.tools.domain.states.LocateQueueState;
import com.steadings.features.tools.game.dtos.LocateSearchDto;
import com.steadings.features.tools.game.formatters.LocateMessageFormatter;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.WorldWorkerManager;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Runs players' searches in the time each server tick has left, one cell for each player in turn,
 * and answers in chat and command storage when one ends.
 */
public final class LocateSearchHandler {
    /** Reports a search that failed. */
    private static final Logger LOGGER = LogManager.getLogger(LocateSearchHandler.class);

    /** The players' searches. */
    private final LocateQueueState<LocateSearchDto> queue = new LocateQueueState<>();

    /** Where results are written. */
    private final LocateResultRepository results;

    /** How long searches may run in one tick. */
    private final LocateConfigDataSource config;

    /** The time used of the current tick. */
    private final LocateBudgetState budget = new LocateBudgetState();

    /** The worker NeoForge runs for the queue now; an earlier one has no work. */
    private Worker worker;

    /** A handler writing its results here, within the config's time. */
    public LocateSearchHandler(LocateResultRepository results, LocateConfigDataSource config) {
        this.results = results;
        this.config = config;
    }

    /** Starts a player's search in place of any they had, and marks their result as pending. */
    public void start(ServerPlayer player, LocateSearchDto search) {
        results.pending(player.server, player.getUUID());
        boolean idle = queue.isEmpty();
        queue.put(player.getUUID(), search);
        if (idle) {
            worker = new Worker(player.server);
            WorldWorkerManager.addWorker(worker);
        }
    }

    /** Drops a player's search, when they have one, leaving a result without a position. */
    public void cancel(MinecraftServer server, UUID player) {
        if (queue.remove(player).isPresent()) results.notFound(server, Optional.of(player));
    }

    /** Ends the search of a player who leaves. */
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            cancel(player.server, player.getUUID());
    }

    /** Ends every search before the world is saved for the last time. */
    public void onStopping(ServerStoppingEvent event) {
        queue.players().forEach(player -> cancel(event.getServer(), player));
    }

    /** Whether searches have time left in the tick the server is in. */
    private boolean timeLeft(MinecraftServer server) {
        return budget.allows(
                server.getTickCount(),
                System.nanoTime(),
                TimeUnit.MILLISECONDS.toNanos(config.tickMillis()));
    }

    /** Looks at one cell for the player whose turn it is. */
    private void step() {
        queue.next()
                .ifPresent(turn -> {
                    UUID player = turn.getKey();
                    LocateSearchDto search = turn.getValue();
                    MinecraftServer server = search.level().getServer();
                    try {
                        search.search().advance();
                    } catch (RuntimeException e) {
                        // It runs other mods' world generation, which must not take the server
                        // down.
                        LOGGER.error("Searching for {} failed", search.landmark(), e);
                        queue.remove(player);
                        results.notFound(server, Optional.of(player));
                        tell(server, player, LocateMessageFormatter.notFound(search.landmark()));
                        return;
                    }
                    if (search.search().done()) finish(server, player, search);
                });
    }

    /** Writes and says what an ended search found. */
    private void finish(MinecraftServer server, UUID player, LocateSearchDto search) {
        queue.remove(player);
        search.search()
                .found()
                .ifPresentOrElse(
                        place -> {
                            results.found(
                                    server,
                                    Optional.of(player),
                                    search.landmark(),
                                    search.level().dimension(),
                                    place);
                            tell(
                                    server,
                                    player,
                                    LocateMessageFormatter.found(
                                            search.landmark(), search.from(), place));
                        },
                        () -> {
                            results.notFound(server, Optional.of(player));
                            tell(
                                    server,
                                    player,
                                    LocateMessageFormatter.notFound(search.landmark()));
                        });
    }

    /** Sends a player a line of chat; they may be another entity than when they asked. */
    private static void tell(MinecraftServer server, UUID id, Component message) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null) player.sendSystemMessage(message);
    }

    /** What NeoForge calls in the time a tick has left. */
    private final class Worker implements WorldWorkerManager.IWorker {
        /** The server whose ticks the time is counted by. */
        private final MinecraftServer server;

        /** A worker for this server. */
        private Worker(MinecraftServer server) {
            this.server = server;
        }

        @Override
        public boolean hasWork() {
            return worker == this && !queue.isEmpty();
        }

        @Override
        public boolean doWork() {
            if (!hasWork()) return false;
            // Asked before the step too, so that the tick's time counts from its first one.
            timeLeft(server);
            step();
            return timeLeft(server);
        }
    }
}
