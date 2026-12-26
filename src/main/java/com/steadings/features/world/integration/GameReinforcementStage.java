package com.steadings.features.world.integration;

import com.steadings.Steadings;
import com.steadings.features.instance.LandmarkRecord;
import com.steadings.features.instance.LandmarkSavedData;
import com.steadings.features.reaction.domain.Limits;
import com.steadings.features.reaction.domain.Reinforcement;
import com.steadings.features.reaction.domain.SpawnAction;
import com.steadings.features.reaction.domain.SpawnOrder;
import com.steadings.features.resident.domain.ResidentSlot;
import com.steadings.features.resident.integration.EntityMaker;
import com.steadings.features.world.domain.LandmarkEvent;
import com.steadings.features.world.domain.ResidentRef;
import com.steadings.features.world.usecases.Arrival;
import com.steadings.features.world.usecases.ReinforcementStage;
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

/** The game's side of one spawn action. */
final class GameReinforcementStage implements ReinforcementStage {
    /** The running server. */
    private final MinecraftServer server;

    /** The landmark's dimension. */
    private final ServerLevel level;

    /** The dimension's landmark state. */
    private final LandmarkSavedData data;

    /** The landmark. */
    private final LandmarkRecord record;

    /** The event being answered. */
    private final LandmarkEvent event;

    /** The places to try. */
    private final SpawnOrder order;

    /** Where those already placed will stand. */
    private final List<AABB> planned;

    /** Names the spawn action among the landmark's. */
    private final String group;

    /** What to bring. */
    private final SpawnAction spawn;

    /** The player they are sent after. */
    private final Optional<UUID> target;

    /** Works on one spawn action of one landmark's event. */
    GameReinforcementStage(
            ReinforcementSpawn owner, String group, SpawnAction spawn, Optional<UUID> target) {
        this.server = owner.server;
        this.level = owner.level;
        this.data = owner.data;
        this.record = owner.record;
        this.event = owner.event;
        this.order = owner.order;
        this.planned = owner.planned;
        this.group = group;
        this.spawn = spawn;
        this.target = target;
    }

    /** Gone when the chunk it was last seen in is loaded with its entities and it is nowhere. */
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
                                        : event.resident().map(ResidentRef::position))
                        .map(LandmarkSavedData::blockPos)
                        .orElseGet(() -> LandmarkSavedData.blockPos(record.position()));
        // Not loaded, so nobody is there to see them and nothing is loaded for them.
        if (!level.isPositionEntityTicking(centre)) return List.of();
        String label = "Landmark '" + record.type() + "', reinforcement";
        Limits limits = record.reactions().limits();
        SpawnSpots spots = new SpawnSpots(centre, order.nearest(limits.reach(), limits.height()));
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
            ready.add(new ReadyReinforcement(level, entity));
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
