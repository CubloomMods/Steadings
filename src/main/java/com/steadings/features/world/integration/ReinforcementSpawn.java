package com.steadings.features.world.integration;

import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;
import com.steadings.features.landmark.domain.entities.LandmarkEventEntity;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.reaction.domain.caches.SpawnOrderCache;
import com.steadings.features.reaction.domain.entities.SpawnActionEntity;
import com.steadings.features.reaction.domain.entities.StepEntity;
import com.steadings.features.reaction.domain.usecases.SpawnReinforcementsParams;
import com.steadings.features.reaction.domain.usecases.SpawnReinforcementsUseCase;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

/** Brings reinforcements to one landmark for one event, within its limits. */
final class ReinforcementSpawn {

    /** The running server. */
    final MinecraftServer server;

    /** The landmark's dimension. */
    final ServerLevel level;

    /** The dimension's landmark state. */
    final SavedLandmarkRepository data;

    /** The landmark. */
    final LandmarkRecordEntity record;

    /** The event being answered. */
    final LandmarkEventEntity event;

    /** The places to try, shared between events so each area is sorted once. */
    final SpawnOrderCache order;

    /** Applies the limits to a spawn action. */
    private final SpawnReinforcementsUseCase spawnReinforcements = new SpawnReinforcementsUseCase();

    /** Where those of every action of this event will stand: all are placed before any is added. */
    final List<AABB> planned = new ArrayList<>();

    /** Spawns the reinforcements that one event brings to one landmark. */
    ReinforcementSpawn(
            MinecraftServer server,
            ServerLevel level,
            SavedLandmarkRepository data,
            LandmarkRecordEntity record,
            LandmarkEventEntity event,
            SpawnOrderCache order) {
        this.server = server;
        this.level = level;
        this.data = data;
        this.record = record;
        this.event = event;
        this.order = order;
    }

    /** The step that brings the reinforcements of one spawn action, when any can come. */
    Optional<StepEntity> prepare(String group, SpawnActionEntity spawn) {
        Optional<UUID> target = spawn.attack() ? event.player() : Optional.empty();
        return spawnReinforcements.execute(
                new SpawnReinforcementsParams(
                        record.memory(),
                        group,
                        spawn.count(),
                        spawn.maxAlive(),
                        record.reactions().limits().alive(),
                        event.dimension(),
                        target,
                        new GameReinforcementStage(this, group, spawn, target)));
    }
}
