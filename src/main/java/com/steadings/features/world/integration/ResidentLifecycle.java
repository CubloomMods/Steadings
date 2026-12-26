package com.steadings.features.world.integration;

import static com.steadings.core.constants.ResidentConstants.RESIDENT_TAG;

import com.steadings.Steadings;
import com.steadings.core.constants.Enums.LandmarkEventKind;
import com.steadings.features.instance.LandmarkRecord;
import com.steadings.features.instance.LandmarkSavedData;
import com.steadings.features.resident.domain.AttackRule;
import com.steadings.features.resident.domain.ResidentSlot;
import com.steadings.features.world.domain.LandmarkEvent;
import com.steadings.features.world.usecases.FillSlotParams;
import com.steadings.features.world.usecases.FillSlotResult;
import com.steadings.features.world.usecases.FillSlotUseCase;
import com.steadings.features.world.usecases.SlotStage;
import com.steadings.shared.DueQueue;
import com.steadings.shared.Point;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Fills resident slots and hears of deaths. A slot ref for a resident is queued when the chunk of
 * its position loads or when its resident dies; if the chunk is gone by the time it is due, the
 * next load queues it again. Nothing is loaded and nothing is polled.
 */
public final class ResidentLifecycle {

    /** A slot together with the landmark and dimension it is in. */
    record SlotRef(ResourceKey<Level> dimension, LandmarkRecord record, ResidentSlot slot) {}

    private record Carried(SlotRef ref, LandmarkSavedData data) {}

    private final DueQueue<SlotRef> queue = new DueQueue<>();

    private final FillSlotUseCase fillSlot = new FillSlotUseCase();

    private final LandmarkEvents events;

    /** Fills resident slots and reports attacks and deaths to the events. */
    public ResidentLifecycle(LandmarkEvents events) {
        this.events = events;
    }

    /** Listens for deaths, conversions, damage and server ticks. */
    public void register(IEventBus bus) {
        // Last, so that a death another mod cancels is never counted.
        bus.addListener(EventPriority.LOWEST, this::died);
        bus.addListener(this::converted);
        bus.addListener(this::damaged);
        ResidentPolicies.register(bus);
        bus.addListener(this::tick);
        bus.addListener((ServerStoppedEvent event) -> queue.clear());
    }

    /**
     * Queues the slots of a landmark that wait for a resident and have their position in this
     * chunk.
     */
    public void chunkLoaded(ServerLevel level, LandmarkRecord record, long chunk) {
        record.slots().stream()
                .filter(slot -> slot.pending() && slot.position().chunk() == chunk)
                .forEach(slot ->
                        queue.add(slot.due(), new SlotRef(level.dimension(), record, slot)));
    }

    private void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        for (var next = queue.poll(now); next.isPresent(); next = queue.poll(now))
            fill(server, next.get(), now);
    }

    /** Fills a due slot and queues it again when it should be looked at later. */
    private void fill(MinecraftServer server, SlotRef ref, long now) {
        ServerLevel level = server.getLevel(ref.dimension());
        if (level == null) return;
        ResidentSlot slot = ref.slot();
        FillSlotResult result =
                fillSlot.execute(
                        new FillSlotParams(
                                slot, ref.record().destroyed(), now, new Placing(level, ref)));
        result.again().ifPresent(due -> queue.add(due, ref));
        if (result.gaveUp()) {
            Steadings.LOG.warn(
                    "Landmark '{}', slot '{}' at {}: '{}' could not spawn, so this slot stays empty for good. A resident "
                            + "with \"respawnSeconds\" is tried again, in landmarks generated after you add it.",
                    ref.record().type(),
                    slot.name(),
                    LandmarkSavedData.blockPos(slot.position()).toShortString(),
                    slot.resident().entity());
        }
    }

    /** The game's side of one slot. */
    private static final class Placing implements SlotStage {
        private final ServerLevel level;
        private final SlotRef ref;
        private Optional<Entity> spawned = Optional.empty();

        /** Works on one slot in one dimension. */
        private Placing(ServerLevel level, SlotRef ref) {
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
                    ResidentSpawner.spawn(level, ref.slot(), tag(level, ref.record(), ref.slot()));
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
            LandmarkSavedData.of(level).setDirty();
        }
    }

    /** What a resident carries to find its slot again, wherever it has gone since. */
    private static CompoundTag tag(ServerLevel level, LandmarkRecord record, ResidentSlot slot) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", level.dimension().location().toString());
        tag.putString("type", record.type());
        tag.putLong("start", record.startChunk());
        tag.putString("slot", slot.name());
        tag.putIntArray(
                "marker",
                new int[] {slot.position().x(), slot.position().y(), slot.position().z()});
        return tag;
    }

    /** Writes on an entity which slot it belongs to. */
    static void mark(Entity entity, CompoundTag tag) {
        entity.getPersistentData().put(RESIDENT_TAG, tag);
    }

    /**
     * After the health is gone and before any death: a hit that was cancelled, blocked or too soon
     * after another never gets here.
     */
    private void damaged(LivingDamageEvent.Post event) {
        Entity entity = event.getEntity();
        Entity culprit = event.getSource().getEntity();
        if (LandmarkEvents.player(culprit).isEmpty()
                || !AttackRule.counts(
                        event.getNewDamage(),
                        event.getReduction(DamageContainer.Reduction.ABSORPTION),
                        event.getSource().is(DamageTypes.THORNS))) return;
        held(entity)
                .filter(ref -> ref.slot().alive())
                .ifPresent(ref -> publish(LandmarkEventKind.ATTACKED, ref, entity, culprit));
    }

    /** Records a resident's death and queues its replacement. */
    private void died(LivingDeathEvent event) {
        Entity entity = event.getEntity();
        slotOf(entity)
                .ifPresent(carried -> {
                    SlotRef ref = carried.ref();
                    long now = entity.getServer().overworld().getGameTime();
                    if (!ref.slot().died(entity.getUUID(), now, !ref.record().destroyed())) return;
                    carried.data().setDirty();
                    if (ref.slot().pending()) queue.add(ref.slot().due(), ref);
                    Steadings.LOG.info(
                            "Resident of '{}', slot '{}', died",
                            ref.record().type(),
                            ref.slot().name());
                    // A destroyed landmark reports too: what its residents go through after that
                    // may still matter.
                    publish(LandmarkEventKind.DIED, ref, entity, event.getSource().getEntity());
                });
    }

    private void publish(LandmarkEventKind kind, SlotRef ref, Entity resident, Entity culprit) {
        ResidentSlot slot = ref.slot();
        events.publish(
                resident.getServer(),
                new LandmarkEvent(
                        kind,
                        ref.dimension().location().toString(),
                        ref.record().type(),
                        ref.record().startChunk(),
                        Optional.of(
                                new LandmarkEvent.ResidentRef(
                                        slot.name(), slot.position(), resident.getUUID())),
                        LandmarkEvents.player(culprit),
                        ref.record().destroyed()));
    }

    /** A villager that becomes a witch or a zombie villager is still the same resident. */
    private void converted(LivingConversionEvent.Post event) {
        Entity from = event.getEntity();
        Entity to = event.getOutcome();
        slotOf(from)
                .ifPresent(carried -> {
                    SlotRef ref = carried.ref();
                    if (!ref.slot().converted(from.getUUID(), to.getUUID(), to.isAddedToLevel()))
                        return;
                    events.withdrawDeath(from.getUUID());
                    mark(to, from.getPersistentData().getCompound(RESIDENT_TAG).copy());
                    ResidentPolicies.setUp(to, ref);
                    carried.data().setDirty();
                });
    }

    /** The slot an entity holds right now: carrying the data of one is not enough. */
    static Optional<SlotRef> held(Entity entity) {
        return slotOf(entity)
                .map(Carried::ref)
                .filter(ref -> ref.slot().occupant().filter(entity.getUUID()::equals).isPresent());
    }

    /** The slot an entity's data names, whether or not it still holds it. */
    private static Optional<Carried> slotOf(Entity entity) {
        MinecraftServer server = entity.getServer();
        if (server == null || !entity.getPersistentData().contains(RESIDENT_TAG))
            return Optional.empty();
        CompoundTag tag = entity.getPersistentData().getCompound(RESIDENT_TAG);
        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("dimension"));
        int[] saved = tag.getIntArray("marker");
        if (dimension == null || saved.length != 3) return Optional.empty();
        ServerLevel home = server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
        if (home == null) return Optional.empty();
        LandmarkSavedData data = LandmarkSavedData.of(home);
        return data.index()
                .get(tag.getString("type"), tag.getLong("start"))
                .flatMap(record ->
                        record.slot(tag.getString("slot"), new Point(saved[0], saved[1], saved[2]))
                                .map(slot ->
                                        new Carried(
                                                new SlotRef(home.dimension(), record, slot),
                                                data)));
    }
}
