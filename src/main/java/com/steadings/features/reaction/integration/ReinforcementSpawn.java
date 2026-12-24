package com.steadings.features.reaction.integration;

import static com.steadings.core.constants.ReactionConstants.LANDMARK_LIMIT;

import com.steadings.Steadings;
import com.steadings.features.event.LandmarkEvent;
import com.steadings.features.instance.LandmarkRecord;
import com.steadings.features.instance.LandmarkSavedData;
import com.steadings.features.reaction.domain.Action;
import com.steadings.features.reaction.domain.Reinforcement;
import com.steadings.features.reaction.domain.Step;
import com.steadings.features.resident.domain.ResidentSlot;
import com.steadings.features.resident.integration.EntityMaker;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;

/** Brings reinforcements to one landmark for one event, within its limits. */
final class ReinforcementSpawn {

    private final MinecraftServer server;
    private final ServerLevel level;
    private final LandmarkSavedData data;
    private final LandmarkRecord record;
    private final LandmarkEvent event;

    /** Reserved in this event and not yet added, so not to be taken for gone. */
    private final Set<UUID> arriving = new HashSet<>();

    /** Where those of every action of this event will stand: all are placed before any is added. */
    private final List<AABB> planned = new ArrayList<>();

    /** Spawns the reinforcements that one event brings to one landmark. */
    ReinforcementSpawn(
            MinecraftServer server,
            ServerLevel level,
            LandmarkSavedData data,
            LandmarkRecord record,
            LandmarkEvent event) {
        this.server = server;
        this.level = level;
        this.data = data;
        this.record = record;
        this.event = event;
    }

    /** Reserves a place for each before any is added, so that the limits hold over a restart. */
    Optional<Step> prepare(String group, Action.Spawn spawn) {
        forgetVanished();
        int wanted =
                Math.min(
                        spawn.count(),
                        record.memory().room(group, spawn.maxAlive(), LANDMARK_LIMIT));
        if (wanted == 0) return Optional.empty();
        BlockPos centre =
                spawn.at()
                        .flatMap(slot ->
                                record.slots().stream()
                                        .filter(candidate -> candidate.name().equals(slot))
                                        .map(ResidentSlot::marker)
                                        .findFirst())
                        .or(() ->
                                spawn.at().isPresent()
                                        ? Optional.empty()
                                        : event.resident().map(LandmarkEvent.ResidentRef::marker))
                        .map(LandmarkSavedData::blockPos)
                        .orElseGet(() -> LandmarkSavedData.blockPos(record.position()));
        // Not loaded, so nobody is there to see them and nothing is loaded for them.
        if (!level.isPositionEntityTicking(centre)) return Optional.empty();
        Optional<UUID> target = spawn.attack() ? event.player() : Optional.empty();
        String label = "Landmark '" + record.type() + "', reinforcement";
        SpawnSpots spots = new SpawnSpots(centre);
        List<Entity> ready = new ArrayList<>();
        for (int i = 0; i < wanted; i++) {
            Optional<Entity> made =
                    EntityMaker.make(
                            level,
                            spawn.entity(),
                            spawn.nbt().orElse(null),
                            centre,
                            0,
                            MobSpawnType.REINFORCEMENT,
                            label);
            if (made.isEmpty()) break;
            Optional<BlockPos> spot = spots.take(level, made.get(), planned);
            if (spot.isEmpty()) break;
            Entity entity = made.get();
            entity.moveTo(
                    spot.get().getX() + 0.5,
                    spot.get().getY(),
                    spot.get().getZ() + 0.5,
                    entity.getYRot(),
                    0);
            Reinforcements.mark(entity, level.dimension(), record, group, target.orElse(null));
            ready.add(entity);
        }
        if (ready.isEmpty()) return Optional.empty();
        return Optional.of(
                new Step(
                        () ->
                                ready.forEach(entity -> {
                                    arriving.add(entity.getUUID());
                                    record.memory()
                                            .count(
                                                    new Reinforcement(
                                                            entity.getUUID(),
                                                            group,
                                                            event.dimension(),
                                                            entity.chunkPosition().toLong(),
                                                            target));
                                }),
                        () -> add(ready),
                        true));
    }

    /** One that was refused frees its place again. */
    private void add(List<Entity> ready) {
        for (Entity entity : ready) {
            try {
                boolean added =
                        record.memory()
                                .arrive(
                                        entity.getUUID(),
                                        () -> {
                                            if (!level.addFreshEntity(entity)) return false;
                                            entity.getPassengers()
                                                    .forEach(rider ->
                                                            rider.getSelfAndPassengers()
                                                                    .forEach(
                                                                            level::addFreshEntity));
                                            return true;
                                        });
                if (!added) {
                    data.setDirty();
                    Steadings.LOG.info(
                            "Landmark '{}': a reinforcement was not allowed to spawn",
                            record.type());
                }
            } catch (RuntimeException broken) {
                Steadings.LOG.error(
                        "Landmark '{}': adding a reinforcement failed, its place stays taken while it may be there",
                        record.type(),
                        broken);
            }
            arriving.remove(entity.getUUID());
        }
    }

    /**
     * Drops those that are gone without the game having said so, which a crash can leave behind:
     * the chunk they were last seen in is loaded with its entities and they are nowhere. One that
     * turns up later is counted again.
     */
    private void forgetVanished() {
        for (Reinforcement one : record.memory().reinforcements()) {
            if (arriving.contains(one.id())) continue;
            ServerLevel where =
                    server.getLevel(
                            ResourceKey.create(
                                    Registries.DIMENSION, ResourceLocation.parse(one.dimension())));
            if (where == null || !where.areEntitiesLoaded(one.chunk())) continue;
            boolean found = false;
            for (ServerLevel any : server.getAllLevels()) found |= any.getEntity(one.id()) != null;
            if (!found && record.memory().forget(one.id())) data.setDirty();
        }
    }
}
