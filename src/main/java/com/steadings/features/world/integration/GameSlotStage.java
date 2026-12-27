package com.steadings.features.world.integration;

import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;
import com.steadings.features.resident.domain.gateways.SlotGateway;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

/** The game's side of one slot. */
final class GameSlotStage implements SlotGateway {
    /** The dimension of the slot. */
    private final ServerLevel level;

    /** The slot and its landmark. */
    private final SlotRef ref;

    /** The resident just spawned, if any. */
    private Optional<Entity> spawned = Optional.empty();

    /** Works on one slot in one dimension. */
    GameSlotStage(ServerLevel level, SlotRef ref) {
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
                ResidentSpawner.spawn(
                        level, ref.slot(), ResidentLifecycle.tag(level, ref.record(), ref.slot()));
        return spawned.map(Entity::getUUID);
    }

    @Override
    public void settle() {
        spawned.ifPresent(entity -> {
            ResidentPolicies.warnUnsupported(entity, ref.slot());
            ResidentPolicies.setUp(entity, ref);
        });
    }

    @Override
    public void changed() {
        SavedLandmarkRepository.of(level).setDirty();
    }
}
