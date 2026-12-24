package com.steadings.features.reaction.integration;

import static com.steadings.core.constants.ReactionConstants.REINFORCEMENT_TAG;

import com.steadings.features.instance.LandmarkRecord;
import com.steadings.features.instance.LandmarkSavedData;
import com.steadings.features.reaction.domain.Reinforcement;
import com.steadings.features.resident.integration.GrudgeAttackGoal;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * Keeps the count of those reactions brought: a death or removal frees a place, unloading does not.
 * Each carries what it needs to be counted again should the list and the world disagree, as after a
 * crash. They are not residents.
 */
public final class Reinforcements {

    /** Listens for reinforcements joining, leaving, dying and turning into other mobs. */
    public void register(IEventBus bus) {
        // Last, so that a join or death another mod cancels is never counted.
        bus.addListener(EventPriority.LOWEST, this::joined);
        bus.addListener(EventPriority.LOWEST, this::died);
        bus.addListener(this::left);
        bus.addListener(this::converted);
    }

    /** What one carries to be known again, wherever it has gone. */
    static void mark(
            Entity entity,
            ResourceKey<Level> home,
            LandmarkRecord record,
            String group,
            Optional<java.util.UUID> target) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", home.location().toString());
        tag.putString("type", record.type());
        tag.putLong("start", record.startChunk());
        tag.putString("group", group);
        target.ifPresent(player -> tag.putUUID("target", player));
        entity.getPersistentData().put(REINFORCEMENT_TAG, tag);
    }

    /** Takes a joining reinforcement into the count and gives it its target again. */
    private void joined(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel)) return;
        Entity entity = event.getEntity();
        with(
                entity,
                (data, record) -> {
                    list(entity, data, record);
                    CompoundTag tag = entity.getPersistentData().getCompound(REINFORCEMENT_TAG);
                    if (tag.hasUUID("target") && entity instanceof Mob mob)
                        GrudgeAttackGoal.hunt(mob, tag.getUUID("target"));
                });
    }

    private void died(LivingDeathEvent event) {
        with(event.getEntity(), (data, record) -> forget(event.getEntity(), data, record));
    }

    /** Frees the place of a reinforcement that is gone, or notes where it was unloaded. */
    private void left(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel)) return;
        Entity entity = event.getEntity();
        with(
                entity,
                (data, record) -> {
                    if (entity.getRemovalReason() != null
                            && entity.getRemovalReason().shouldDestroy()) {
                        forget(entity, data, record);
                    } else {
                        record.memory()
                                .reinforcement(entity.getUUID())
                                .ifPresent(known -> {
                                    record.memory()
                                            .count(
                                                    known.seen(
                                                            entity.level()
                                                                    .dimension()
                                                                    .location()
                                                                    .toString(),
                                                            entity.chunkPosition().toLong()));
                                    data.setDirty();
                                });
                    }
                });
    }

    /**
     * What one turns into is still one of them. Listed here if it is already in the world,
     * otherwise when it joins.
     */
    private void converted(LivingConversionEvent.Post event) {
        Entity from = event.getEntity();
        Entity to = event.getOutcome();
        with(
                from,
                (data, record) -> {
                    to.getPersistentData()
                            .put(
                                    REINFORCEMENT_TAG,
                                    from.getPersistentData().getCompound(REINFORCEMENT_TAG).copy());
                    forget(from, data, record);
                    if (to.isAddedToLevel()) list(to, data, record);
                });
    }

    /** Counts a reinforcement that the landmark does not know yet. */
    private void list(Entity entity, LandmarkSavedData data, LandmarkRecord record) {
        if (record.memory().reinforcement(entity.getUUID()).isPresent()) return;
        CompoundTag tag = entity.getPersistentData().getCompound(REINFORCEMENT_TAG);
        record.memory()
                .count(
                        new Reinforcement(
                                entity.getUUID(),
                                tag.getString("group"),
                                entity.level().dimension().location().toString(),
                                entity.chunkPosition().toLong(),
                                tag.hasUUID("target")
                                        ? Optional.of(tag.getUUID("target"))
                                        : Optional.empty()));
        data.setDirty();
    }

    /** Frees a reinforcement's place. */
    private static void forget(Entity entity, LandmarkSavedData data, LandmarkRecord record) {
        if (record.memory().forget(entity.getUUID())) data.setDirty();
    }

    /** Runs with the landmark an entity's data names, if it is a reinforcement. */
    private static void with(Entity entity, BiConsumer<LandmarkSavedData, LandmarkRecord> action) {
        MinecraftServer server = entity.getServer();
        if (server == null || !entity.getPersistentData().contains(REINFORCEMENT_TAG)) return;
        CompoundTag tag = entity.getPersistentData().getCompound(REINFORCEMENT_TAG);
        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("dimension"));
        if (dimension == null) return;
        ServerLevel home = server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
        if (home == null) return;
        LandmarkSavedData data = LandmarkSavedData.of(home);
        data.index()
                .get(tag.getString("type"), tag.getLong("start"))
                .ifPresent(record -> action.accept(data, record));
    }
}
