package com.steadings.features.world.integration;

import static com.steadings.core.constants.Constants.Log.LOG;

import com.steadings.features.instance.LandmarkSavedData;
import com.steadings.features.reaction.domain.caches.SpawnOrderCache;
import com.steadings.features.reaction.domain.usecases.RunReactionsParams;
import com.steadings.features.reaction.domain.usecases.RunReactionsUseCase;
import com.steadings.features.world.domain.LandmarkEvent;
import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** Answers landmark events with the landmark's reactions. */
public final class ReactionRunner {
    /** The game-free rules of reactions. */
    private final RunReactionsUseCase runReactions = new RunReactionsUseCase();

    /** The places reinforcements are tried at, kept between events. */
    private final SpawnOrderCache spawnOrder = new SpawnOrderCache();

    /** Runs the rules of the landmark an event belongs to. Server thread only. */
    public void react(MinecraftServer server, LandmarkEvent event) {
        Optional<ServerLevel> found = LandmarkSavedData.level(server, event.dimension());
        if (found.isEmpty()) return;
        ServerLevel level = found.get();
        LandmarkSavedData data = LandmarkSavedData.of(level);
        data.index()
                .get(event.type(), event.startChunk())
                .filter(record -> !record.reactions().isEmpty())
                .ifPresent(record -> {
                    ReactionScene scene =
                            new ReactionScene(server, level, data, record, event, spawnOrder);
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
