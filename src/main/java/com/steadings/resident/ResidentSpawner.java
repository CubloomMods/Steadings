package com.steadings.resident;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.steadings.Steadings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.event.EventHooks;

/** Puts a resident at its marker: persistent, facing the way the front of the template faces, otherwise as the game would spawn it. */
final class ResidentSpawner {
    private ResidentSpawner() {}

    static void spawn(ServerLevelAccessor level, BlockPos pos, Rotation rotation, String slot, Resident resident) {
        try {
            place(level, pos, rotation, slot, resident);
        } catch (RuntimeException failed) {
            // Another mod's entity or odd nbt must not break chunk generation.
            Steadings.LOG.error("Resident slot '{}': could not place '{}' at {}", slot, resident.entity(), pos.toShortString(), failed);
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
        float yaw = rotation.rotate(Direction.NORTH).toYRot();   // the front of a template is its north side
        stand(entity, pos, yaw);
        if (entity instanceof Mob mob) {
            EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        }
        // After the game's own spawn setup, so that what the pack creator asked for wins over its random choices.
        resident.nbt().ifPresent(snbt -> apply(entity, slot, snbt));
        stand(entity, pos, yaw);
        if (entity instanceof Mob mob) mob.setPersistenceRequired();
        // Added one by one: addFreshEntityWithPassengers hides that the game or another mod refused the entity.
        if (!level.addFreshEntity(entity)) {
            Steadings.LOG.info("Resident slot '{}': '{}' was not allowed to spawn at {}", slot, resident.entity(), pos.toShortString());
            return;
        }
        entity.getPassengers().forEach(passenger -> passenger.getSelfAndPassengers().forEach(level::addFreshEntity));
        Steadings.LOG.info("Resident '{}' added in slot '{}' at {}", resident.entity(), slot, pos.toShortString());
    }

    private static void stand(Entity entity, BlockPos pos, float yaw) {
        entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
        entity.setYHeadRot(yaw);
        entity.setYBodyRot(yaw);
    }

    private static void apply(Entity entity, String slot, String snbt) {
        try {
            CompoundTag extra = TagParser.parseTag(snbt);
            Resident.PROTECTED_NBT_KEYS.forEach(extra::remove);
            CompoundTag tag = entity.saveWithoutId(new CompoundTag());
            tag.merge(extra);
            entity.load(tag);
        } catch (CommandSyntaxException invalid) {
            Steadings.LOG.warn("Resident slot '{}': bad nbt ({})", slot, invalid.getMessage());
        }
    }
}
