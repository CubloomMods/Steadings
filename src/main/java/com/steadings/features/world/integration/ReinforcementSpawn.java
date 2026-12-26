package com.steadings.features.world.integration;

import com.steadings.Steadings;
import com.steadings.features.instance.LandmarkRecord;
import com.steadings.features.instance.LandmarkSavedData;
import com.steadings.features.reaction.domain.Action;
import com.steadings.features.reaction.domain.Limits;
import com.steadings.features.reaction.domain.Reinforcement;
import com.steadings.features.reaction.domain.SpawnOrder;
import com.steadings.features.reaction.domain.Step;
import com.steadings.features.resident.domain.ResidentSlot;
import com.steadings.features.resident.integration.EntityMaker;
import com.steadings.features.world.domain.LandmarkEvent;
import com.steadings.features.world.usecases.Arrival;
import com.steadings.features.world.usecases.ReinforcementStage;
import com.steadings.features.world.usecases.SpawnReinforcementsParams;
import com.steadings.features.world.usecases.SpawnReinforcementsUseCase;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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

    /** The places to try, shared between events so each area is sorted once. */
    private final SpawnOrder order;

    private final SpawnReinforcementsUseCase spawnReinforcements = new SpawnReinforcementsUseCase();

    /** Where those of every action of this event will stand: all are placed before any is added. */
    private final List<AABB> planned = new ArrayList<>();

    /** Spawns the reinforcements that one event brings to one landmark. */
    ReinforcementSpawn(
            MinecraftServer server,
            ServerLevel level,
            LandmarkSavedData data,
            LandmarkRecord record,
            LandmarkEvent event,
            SpawnOrder order) {
        this.server = server;
        this.level = level;
        this.data = data;
        this.record = record;
        this.event = event;
        this.order = order;
    }

    /** The step that brings the reinforcements of one spawn action, when any can come. */
    Optional<Step> prepare(String group, Action.Spawn spawn) {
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
                        new Stage(group, spawn, target)));
    }

    /** One entity that is ready to be added. */
    private record Made(ServerLevel level, Entity entity) implements Arrival {
        @Override
        public UUID id() {
            return entity.getUUID();
        }

        @Override
        public long chunk() {
            return entity.chunkPosition().toLong();
        }

        @Override
        public boolean add() {
            if (!level.addFreshEntity(entity)) return false;
            entity.getPassengers()
                    .forEach(rider -> rider.getSelfAndPassengers().forEach(level::addFreshEntity));
            return true;
        }
    }

    /** The game's side of one spawn action. */
    private final class Stage implements ReinforcementStage {
        private final String group;
        private final Action.Spawn spawn;
        private final Optional<UUID> target;

        private Stage(String group, Action.Spawn spawn, Optional<UUID> target) {
            this.group = group;
            this.spawn = spawn;
            this.target = target;
        }

        /**
         * Gone when the chunk it was last seen in is loaded with its entities and it is nowhere.
         */
        @Override
        public boolean vanished(Reinforcement one) {
            ServerLevel where =
                    server.getLevel(
                            ResourceKey.create(
                                    Registries.DIMENSION, ResourceLocation.parse(one.dimension())));
            if (where == null || !where.areEntitiesLoaded(one.chunk())) return false;
            boolean found = false;
            for (ServerLevel any : server.getAllLevels()) found |= any.getEntity(one.id()) != null;
            return !found;
        }

        @Override
        public List<Arrival> prepare(int wanted) {
            BlockPos centre =
                    spawn.at()
                            .flatMap(slot ->
                                    record.slots().stream()
                                            .filter(candidate -> candidate.name().equals(slot))
                                            .map(ResidentSlot::position)
                                            .findFirst())
                            .or(() ->
                                    spawn.at().isPresent()
                                            ? Optional.empty()
                                            : event.resident()
                                                    .map(LandmarkEvent.ResidentRef::position))
                            .map(LandmarkSavedData::blockPos)
                            .orElseGet(() -> LandmarkSavedData.blockPos(record.position()));
            // Not loaded, so nobody is there to see them and nothing is loaded for them.
            if (!level.isPositionEntityTicking(centre)) return List.of();
            String label = "Landmark '" + record.type() + "', reinforcement";
            Limits limits = record.reactions().limits();
            SpawnSpots spots =
                    new SpawnSpots(centre, order.nearest(limits.reach(), limits.height()));
            List<Arrival> ready = new ArrayList<>();
            for (int i = 0; i < wanted; i++) {
                Optional<Entity> made =
                        EntityMaker.make(
                                level,
                                spawn.entity(),
                                spawn.nbt(),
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
                Reinforcements.mark(entity, level.dimension(), record, group, target);
                ready.add(new Made(level, entity));
            }
            return ready;
        }

        @Override
        public void changed() {
            data.setDirty();
        }

        @Override
        public void refused() {
            Steadings.LOG.info(
                    "Landmark '{}': a reinforcement was not allowed to spawn", record.type());
        }

        @Override
        public void failed(RuntimeException error) {
            Steadings.LOG.error(
                    "Landmark '{}': adding a reinforcement failed, its place stays taken while it may be there",
                    record.type(),
                    error);
        }
    }
}
