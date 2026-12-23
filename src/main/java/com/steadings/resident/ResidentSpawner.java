package com.steadings.resident;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.steadings.Steadings;
import com.steadings.instance.LandmarkSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.event.EventHooks;

import java.util.Optional;

/** Puts a resident at its marker: persistent, facing the way the front of the template faces, otherwise as the game would spawn it. */
final class ResidentSpawner {
    private ResidentSpawner() {}

    /** @return the resident now in the world, or empty when the game, a mod or the definition would not allow it */
    static Optional<Entity> spawn(ServerLevel level, ResidentSlot slot, CompoundTag tag) {
        BlockPos pos = LandmarkSavedData.blockPos(slot.marker());
        try {
            return place(level, pos, Rotation.values()[slot.rotation()], slot, tag);
        } catch (RuntimeException failed) {
            // Another mod's entity or odd nbt must not stop the server.
            Steadings.LOG.error("Resident slot '{}': could not place '{}' at {}", slot.name(), slot.resident().entity(),
                    pos.toShortString(), failed);
            return Optional.empty();
        }
    }

    private static Optional<Entity> place(ServerLevel level, BlockPos pos, Rotation rotation, ResidentSlot slot, CompoundTag tag) {
        Resident resident = slot.resident();
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(resident.entity()));
        if (type.isEmpty()) {
            Steadings.LOG.warn("Resident slot '{}': there is no entity '{}' (is its mod installed?)", slot.name(), resident.entity());
            return Optional.empty();
        }
        Entity entity = type.get().create(level);
        if (entity == null) {
            Steadings.LOG.warn("Resident slot '{}': could not create '{}'", slot.name(), resident.entity());
            return Optional.empty();
        }
        float yaw = rotation.rotate(Direction.NORTH).toYRot();   // the front of a template is its north side
        stand(entity, pos, yaw);
        if (entity instanceof Mob mob) {
            EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        }
        // After the game's own spawn setup, so that what the pack creator asked for wins over its random choices.
        resident.nbt().ifPresent(snbt -> apply(entity, slot.name(), snbt));
        stand(entity, pos, yaw);
        if (entity instanceof Mob mob) mob.setPersistenceRequired();
        ResidentLifecycle.mark(entity, tag);
        // Added one by one: addFreshEntityWithPassengers hides that the game or another mod refused the entity.
        if (!level.addFreshEntity(entity)) {
            Steadings.LOG.info("Resident slot '{}': '{}' was not allowed to spawn at {}", slot.name(), resident.entity(),
                    pos.toShortString());
            return Optional.empty();
        }
        entity.getPassengers().forEach(passenger -> passenger.getSelfAndPassengers().forEach(level::addFreshEntity));
        Steadings.LOG.info("Resident '{}' added in slot '{}' at {}", resident.entity(), slot.name(), pos.toShortString());
        return Optional.of(entity);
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
            if (!extra.contains("Offers") && entity instanceof Villager villager) forgetOffers(villager);
        } catch (CommandSyntaxException invalid) {
            Steadings.LOG.warn("Resident slot '{}': bad nbt ({})", slot, invalid.getMessage());
        }
    }

    /**
     * Saving a villager above builds its trades for the profession it had before the nbt, usually none, and loading
     * keeps that empty list. A change of profession is the game's way to drop it, so the next look builds it again.
     */
    private static void forgetOffers(Villager villager) {
        VillagerData data = villager.getVillagerData();
        villager.setVillagerData(data.setProfession(VillagerProfession.NONE));
        villager.setVillagerData(data);
    }
}
