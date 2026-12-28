package com.steadings.features.resident.game.services;

import static com.steadings.core.constants.Constants.Log.LOG;
import static com.steadings.core.constants.Constants.Resident.PROTECTED_NBT_KEYS;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Optional;
import net.minecraft.core.BlockPos;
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
import net.minecraftforge.event.ForgeEventFactory;

/**
 * Makes a configured entity ready to be added: the game's own spawn setup, then what the creator's
 * nbt says.
 */
public final class EntityService {
    /** No instances: only static members. */
    private EntityService() {}

    /**
     * Makes an entity, not yet in the world, logging under label; empty when there is no such
     * entity or it cannot be made.
     */
    public static Optional<Entity> make(
            ServerLevel level,
            String id,
            Optional<String> nbt,
            BlockPos pos,
            float yaw,
            MobSpawnType reason,
            String label) {
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(id));
        if (type.isEmpty()) {
            LOG.warn("{}: there is no entity '{}' (is its mod installed?)", label, id);
            return Optional.empty();
        }
        Entity entity = type.get().create(level);
        if (entity == null) {
            LOG.warn("{}: could not create '{}'", label, id);
            return Optional.empty();
        }
        stand(entity, pos, yaw);
        if (entity instanceof Mob mob) {
            ForgeEventFactory.onFinalizeSpawn(
                    mob, level, level.getCurrentDifficultyAt(pos), reason, null, null);
        }
        // After the game's own spawn setup, so that what the pack creator asked for wins over its
        // random choices.
        nbt.ifPresent(snbt -> apply(entity, label, snbt));
        stand(entity, pos, yaw);
        return Optional.of(entity);
    }

    /** Puts an entity on a block, facing a yaw. */
    private static void stand(Entity entity, BlockPos pos, float yaw) {
        entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
        entity.setYHeadRot(yaw);
        entity.setYBodyRot(yaw);
    }

    /** Puts the creator's nbt over the game's own setup, without the keys Steadings owns. */
    private static void apply(Entity entity, String label, String snbt) {
        try {
            CompoundTag extra = TagParser.parseTag(snbt);
            PROTECTED_NBT_KEYS.forEach(extra::remove);
            CompoundTag tag = entity.saveWithoutId(new CompoundTag());
            tag.merge(extra);
            entity.load(tag);
            if (!extra.contains("Offers") && entity instanceof Villager villager)
                forgetOffers(villager);
        } catch (CommandSyntaxException invalid) {
            LOG.warn("{}: bad nbt ({})", label, invalid.getMessage());
        }
    }

    /**
     * Saving a villager above builds its trades for the profession it had before the nbt, usually
     * none, and loading keeps that empty list. A change of profession is the game's way to drop it,
     * so the next look builds it again.
     */
    private static void forgetOffers(Villager villager) {
        VillagerData data = villager.getVillagerData();
        villager.setVillagerData(data.setProfession(VillagerProfession.NONE));
        villager.setVillagerData(data);
    }
}
