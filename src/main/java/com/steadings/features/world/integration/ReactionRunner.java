package com.steadings.features.world.integration;

import com.steadings.Steadings;
import com.steadings.features.instance.LandmarkSavedData;
import com.steadings.features.reaction.domain.SpawnOrder;
import com.steadings.features.reaction.usecases.RunReactionsParams;
import com.steadings.features.reaction.usecases.RunReactionsUseCase;
import com.steadings.features.world.domain.LandmarkEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** Answers landmark events with the landmark's reactions. */
public final class ReactionRunner {
    /** The game-free rules of reactions. */
    private final RunReactionsUseCase runReactions = new RunReactionsUseCase();

    /** The places reinforcements are tried at, kept between events. */
    private final SpawnOrder spawnOrder = new SpawnOrder();

    /** Runs the rules of the landmark an event belongs to. Server thread only. */
    public void react(MinecraftServer server, LandmarkEvent event) {
        ServerLevel level =
                server.getLevel(
                        ResourceKey.create(
                                Registries.DIMENSION, ResourceLocation.parse(event.dimension())));
        if (level == null) return;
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
                                            Steadings.LOG.error(
                                                    "Landmark '{}': {} failed",
                                                    record.type(),
                                                    action,
                                                    failed)));
                });
    }
}
