package com.steadings.features.landmark.reaction.game.handlers;

import static com.steadings.core.constants.Constants.Log.LOG;

import com.steadings.features.landmark.domain.entities.LandmarkEventEntity;
import com.steadings.features.landmark.domain.repositories.LandmarkRepository;
import com.steadings.features.landmark.reaction.game.gateways.GameReactionGateway;
import com.steadings.features.reaction.domain.caches.SpawnOrderCache;
import com.steadings.features.reaction.domain.usecases.RunReactionsParams;
import com.steadings.features.reaction.domain.usecases.RunReactionsUseCase;
import com.steadings.shared.game.services.DimensionService;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** Answers landmark events with the landmark's reactions. */
public final class ReactionHandler {
    /** The landmarks of each dimension. */
    private final Function<ServerLevel, LandmarkRepository> repositories;

    /** Answers events from the landmarks of each dimension. */
    public ReactionHandler(Function<ServerLevel, LandmarkRepository> repositories) {
        this.repositories = repositories;
    }

    /** The game-free rules of reactions. */
    private final RunReactionsUseCase runReactions = new RunReactionsUseCase();

    /** The places reinforcements are tried at, kept between events. */
    private final SpawnOrderCache spawnOrder = new SpawnOrderCache();

    /** Runs the rules of the landmark an event belongs to. Server thread only. */
    public void react(MinecraftServer server, LandmarkEventEntity event) {
        Optional<ServerLevel> found = DimensionService.level(server, event.dimension());
        if (found.isEmpty()) return;
        ServerLevel level = found.get();
        LandmarkRepository data = repositories.apply(level);
        data.index()
                .get(event.type(), event.startChunk())
                .filter(record -> !record.reactions().isEmpty())
                .ifPresent(record -> {
                    GameReactionGateway scene =
                            new GameReactionGateway(server, level, data, record, event, spawnOrder);
                    runReactions.execute(
                            new RunReactionsParams(
                                    record.reactions(),
                                    record.memory(),
                                    scene.trigger(),
                                    scene,
                                    (action, failed) ->
                                            LOG.error(
                                                    "Landmark '{}': {} failed",
                                                    record.type(),
                                                    action,
                                                    failed)));
                });
    }
}
