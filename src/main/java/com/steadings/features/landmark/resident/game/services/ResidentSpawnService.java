package com.steadings.features.landmark.resident.game.services;

import static com.steadings.core.constants.Constants.Log.LOG;

import com.steadings.features.landmark.resident.game.handlers.ResidentLifecycleHandler;
import com.steadings.features.resident.domain.entities.ResidentEntity;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.features.resident.game.services.EntityService;
import com.steadings.shared.game.mappers.PointMapper;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Rotation;

/**
 * Puts a resident at its position: persistent, facing the way the front of the template faces,
 * otherwise as the game would spawn it.
 */
public final class ResidentSpawnService {
    /** No instances: only static members. */
    private ResidentSpawnService() {}

    /**
     * Places a slot's resident, or returns empty when the game, a mod or the definition does not
     * allow it.
     */
    public static Optional<Entity> spawn(
            ServerLevel level, ResidentSlotEntity slot, CompoundTag tag) {
        BlockPos pos = PointMapper.blockPos(slot.position());
        try {
            return place(level, pos, Rotation.values()[slot.rotation()], slot, tag);
        } catch (RuntimeException failed) {
            // Another mod's entity or odd nbt must not stop the server.
            LOG.error(
                    "Resident slot '{}': could not place '{}' at {}",
                    slot.name(),
                    slot.resident().entity(),
                    pos.toShortString(),
                    failed);
            return Optional.empty();
        }
    }

    /** Makes the entity and adds it, or nothing when it is refused. */
    private static Optional<Entity> place(
            ServerLevel level,
            BlockPos pos,
            Rotation rotation,
            ResidentSlotEntity slot,
            CompoundTag tag) {
        ResidentEntity resident = slot.resident();
        // Given as the building was saved, where its front is north.
        Direction saved =
                switch (slot.resident().policy().manner().facing()) {
                    case NORTH -> Direction.NORTH;
                    case EAST -> Direction.EAST;
                    case SOUTH -> Direction.SOUTH;
                    case WEST -> Direction.WEST;
                };
        float yaw = rotation.rotate(saved).toYRot();
        Optional<Entity> made =
                EntityService.make(
                        level,
                        resident.entity(),
                        resident.nbt(),
                        pos,
                        yaw,
                        MobSpawnType.STRUCTURE,
                        "Resident slot '" + slot.name() + "'");
        if (made.isEmpty()) return made;
        Entity entity = made.get();
        if (entity instanceof Mob mob) mob.setPersistenceRequired();
        ResidentLifecycleHandler.mark(entity, tag);
        // Added one by one: addFreshEntityWithPassengers hides that the game or another mod refused
        // the entity.
        if (!level.addFreshEntity(entity)) {
            LOG.info(
                    "Resident slot '{}': '{}' was not allowed to spawn at {}",
                    slot.name(),
                    resident.entity(),
                    pos.toShortString());
            return Optional.empty();
        }
        entity.getPassengers()
                .forEach(passenger ->
                        passenger.getSelfAndPassengers().forEach(level::addFreshEntity));
        LOG.info(
                "Resident '{}' added in slot '{}' at {}",
                resident.entity(),
                slot.name(),
                pos.toShortString());
        return made;
    }
}
