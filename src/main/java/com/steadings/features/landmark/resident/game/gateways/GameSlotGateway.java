package com.steadings.features.landmark.resident.game.gateways;

import com.steadings.features.landmark.domain.repositories.LandmarkRepository;
import com.steadings.features.landmark.resident.game.dtos.SlotRefDto;
import com.steadings.features.landmark.resident.game.handlers.ResidentLifecycleHandler;
import com.steadings.features.landmark.resident.game.handlers.ResidentPolicyHandler;
import com.steadings.features.landmark.resident.game.services.ResidentSpawnService;
import com.steadings.features.resident.domain.gateways.SlotGateway;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

/** The game's side of one slot. */
public final class GameSlotGateway implements SlotGateway {
    /** The dimension of the slot. */
    private final ServerLevel level;

    /** The slot and its landmark. */
    private final SlotRefDto ref;

    /** The resident just spawned, if any. */
    private Optional<Entity> spawned = Optional.empty();

    /** The landmarks of each dimension. */
    private final Function<ServerLevel, LandmarkRepository> repositories;

    /** Works on one slot in one dimension. */
    public GameSlotGateway(
            ServerLevel level,
            SlotRefDto ref,
            Function<ServerLevel, LandmarkRepository> repositories) {
        this.repositories = repositories;
        this.level = level;
        this.ref = ref;
    }

    @Override
    public boolean positionLoaded() {
        long chunk = ref.slot().position().chunk();
        return level.getChunkSource().getChunkNow(ChunkPos.getX(chunk), ChunkPos.getZ(chunk))
                != null;
    }

    @Override
    public boolean entitiesLoaded() {
        return level.areEntitiesLoaded(ref.slot().position().chunk());
    }

    @Override
    public Optional<UUID> spawn() {
        spawned =
                ResidentSpawnService.spawn(
                        level,
                        ref.slot(),
                        ResidentLifecycleHandler.tag(level, ref.record(), ref.slot()));
        return spawned.map(Entity::getUUID);
    }

    @Override
    public void settle() {
        spawned.ifPresent(entity -> {
            ResidentPolicyHandler.warnUnsupported(entity, ref.slot());
            ResidentPolicyHandler.setUp(entity, ref);
        });
    }

    @Override
    public void changed() {
        repositories.apply(level).setDirty();
    }
}
