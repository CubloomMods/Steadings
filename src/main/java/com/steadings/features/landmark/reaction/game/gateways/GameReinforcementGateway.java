package com.steadings.features.landmark.reaction.game.gateways;

import static com.steadings.core.constants.Constants.Log.LOG;

import com.steadings.features.landmark.domain.entities.LandmarkEventEntity;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.landmark.domain.entities.ResidentRefEntity;
import com.steadings.features.landmark.domain.repositories.LandmarkRepository;
import com.steadings.features.landmark.reaction.game.calculators.SpawnSpotCalculator;
import com.steadings.features.landmark.reaction.game.handlers.ReinforcementHandler;
import com.steadings.features.landmark.reaction.game.services.ReinforcementSpawnService;
import com.steadings.features.reaction.domain.caches.SpawnOrderCache;
import com.steadings.features.reaction.domain.entities.LimitsEntity;
import com.steadings.features.reaction.domain.entities.ReinforcementEntity;
import com.steadings.features.reaction.domain.entities.SpawnActionEntity;
import com.steadings.features.reaction.domain.gateways.ArrivalGateway;
import com.steadings.features.reaction.domain.gateways.ReinforcementGateway;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.features.resident.game.services.EntityService;
import com.steadings.shared.game.mappers.PointMapper;
import com.steadings.shared.game.services.DimensionService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;

/** The game's side of one spawn action. */
public final class GameReinforcementGateway implements ReinforcementGateway {
    /** The running server. */
    private final MinecraftServer server;

    /** The landmark's dimension. */
    private final ServerLevel level;

    /** The dimension's landmark state. */
    private final LandmarkRepository data;

    /** The landmark. */
    private final LandmarkRecordEntity record;

    /** The event being answered. */
    private final LandmarkEventEntity event;

    /** The places to try. */
    private final SpawnOrderCache order;

    /** Where those already placed will stand. */
    private final List<AABB> planned;

    /** Names the spawn action among the landmark's. */
    private final String group;

    /** What to bring. */
    private final SpawnActionEntity spawn;

    /** The player they are sent after. */
    private final Optional<UUID> target;

    /** Works on one spawn action of one landmark's event. */
    public GameReinforcementGateway(
            ReinforcementSpawnService owner,
            String group,
            SpawnActionEntity spawn,
            Optional<UUID> target) {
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
    public boolean vanished(ReinforcementEntity one) {
        Optional<ServerLevel> where = DimensionService.level(server, one.dimension());
        if (where.filter(seen -> seen.areEntitiesLoaded(one.chunk())).isEmpty()) return false;
        boolean found = false;
        for (ServerLevel any : server.getAllLevels()) found |= any.getEntity(one.id()) != null;
        return !found;
    }

    @Override
    public List<ArrivalGateway> prepare(int wanted) {
        BlockPos centre =
                spawn.at()
                        .flatMap(slot ->
                                record.slots().stream()
                                        .filter(candidate -> candidate.name().equals(slot))
                                        .map(ResidentSlotEntity::position)
                                        .findFirst())
                        .or(() ->
                                spawn.at().isPresent()
                                        ? Optional.empty()
                                        : event.resident().map(ResidentRefEntity::position))
                        .map(PointMapper::blockPos)
                        .orElseGet(() -> PointMapper.blockPos(record.position()));
        // Not loaded, so nobody is there to see them and nothing is loaded for them.
        if (!level.isPositionEntityTicking(centre)) return List.of();
        String label = "Landmark '" + record.type() + "', reinforcement";
        LimitsEntity limits = record.reactions().limits();
        SpawnSpotCalculator spots =
                new SpawnSpotCalculator(centre, order.nearest(limits.reach(), limits.height()));
        List<ArrivalGateway> ready = new ArrayList<>();
        for (int i = 0; i < wanted; i++) {
            Optional<Entity> made =
                    EntityService.make(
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
            ReinforcementHandler.mark(entity, level.dimension(), record, group, target);
            ready.add(new ReadyArrivalGateway(level, entity));
        }
        return ready;
    }

    @Override
    public void changed() {
        data.setDirty();
    }

    @Override
    public void refused() {
        LOG.info("Landmark '{}': a reinforcement was not allowed to spawn", record.type());
    }

    @Override
    public void failed(RuntimeException error) {
        LOG.error(
                "Landmark '{}': adding a reinforcement failed, its place stays taken while it may be there",
                record.type(),
                error);
    }
}
