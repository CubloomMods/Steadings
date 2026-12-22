package com.steadings.resident;

import com.mojang.serialization.JsonOps;
import com.steadings.Steadings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Rotation;

/** Puts the configured resident of a slot at its marker: persistent, close to home, facing the way the door of the template faces. */
final class ResidentSpawner {
    private static final int HOME_RADIUS = 8;

    private ResidentSpawner() {}

    static void spawn(ServerLevelAccessor level, BlockPos pos, Rotation rotation, String landmark, String slot) {
        ResidentsConfig config = ResidentsFile.current();
        switch (SpawnDecision.decide(landmark, slot, config)) {
            case SpawnDecision.NotConfigured ignored -> Steadings.LOG.debug("Resident slot '{}' has nobody configured", slot);
            case SpawnDecision.BadEntity bad -> Steadings.LOG.warn("Resident slot '{}': '{}' is not an entity id", bad.slot(), bad.entity());
            case SpawnDecision.Spawn spawn -> place(level, pos, rotation, slot, spawn.resident());
        }
    }

    private static void place(ServerLevelAccessor level, BlockPos pos, Rotation rotation, String slot, Resident resident) {
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(resident.entity()));
        if (type.isEmpty()) {
            Steadings.LOG.warn("Resident slot '{}': there is no entity '{}' (is its mod installed?)", slot, resident.entity());
            return;
        }
        Entity entity = type.get().create(level.getLevel());
        if (entity == null) {
            Steadings.LOG.warn("Resident slot '{}': could not create '{}'", slot, resident.entity());
            return;
        }
        float yaw = rotation.rotate(Direction.NORTH).toYRot();   // the templates' doors are on their north side
        entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
        if (!resident.nbt().entrySet().isEmpty()) {
            CompoundTag.CODEC.parse(JsonOps.INSTANCE, resident.nbt()).resultOrPartial(
                    message -> Steadings.LOG.warn("Resident slot '{}': bad nbt ({})", slot, message)).ifPresent(extra -> {
                CompoundTag tag = entity.saveWithoutId(new CompoundTag());
                tag.merge(extra);
                entity.load(tag);
            });
        }
        if (entity instanceof Mob mob) {
            mob.setPersistenceRequired();
            mob.restrictTo(pos, HOME_RADIUS);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        }
        level.addFreshEntityWithPassengers(entity);
        Steadings.LOG.info("Resident '{}' placed in slot '{}' at {}", resident.entity(), slot, pos.toShortString());
    }
}
