package com.steadings.resident;

import com.steadings.Steadings;
import com.steadings.instance.LandmarkRecord;
import com.steadings.instance.LandmarkSavedData;
import com.steadings.instance.Point;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.function.BiConsumer;

/**
 * Fills resident slots and hears of deaths. A slot waiting for a resident is queued when the chunk of its marker loads or when its
 * resident dies; if the chunk is gone by the time it is due, the next load queues it again. Nothing is loaded and nothing is polled.
 */
public final class ResidentLifecycle {
    private static final String TAG = Steadings.MOD_ID;
    private static final int ENTITIES_LOADING_RETRY_TICKS = 20;

    private record Waiting(ResourceKey<Level> dimension, LandmarkRecord record, ResidentSlot slot) {}

    private final DueQueue<Waiting> queue = new DueQueue<>();

    public void register(IEventBus bus) {
        // Last, so that a death another mod cancels is never counted.
        bus.addListener(EventPriority.LOWEST, this::died);
        bus.addListener(this::converted);
        bus.addListener(this::tick);
        bus.addListener((ServerStoppedEvent event) -> queue.clear());
    }

    /** Queues the slots of a landmark that wait for a resident and have their marker in this chunk. */
    public void chunkLoaded(ServerLevel level, LandmarkRecord record, long chunk) {
        record.slots().stream().filter(slot -> slot.pending() && slot.marker().chunk() == chunk)
                .forEach(slot -> queue.add(slot.due(), new Waiting(level.dimension(), record, slot)));
    }

    private void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        for (var next = queue.poll(now); next.isPresent(); next = queue.poll(now)) fill(server, next.get(), now);
    }

    private void fill(MinecraftServer server, Waiting waiting, long now) {
        ResidentSlot slot = waiting.slot();
        ServerLevel level = server.getLevel(waiting.dimension());
        // A later due time or a destroyed landmark makes this entry stale.
        if (level == null || waiting.record().destroyed() || !slot.readyAt(now)) return;
        long chunk = slot.marker().chunk();
        if (level.getChunkSource().getChunkNow(ChunkPos.getX(chunk), ChunkPos.getZ(chunk)) == null) return;
        if (!level.areEntitiesLoaded(chunk)) {
            queue.add(now + ENTITIES_LOADING_RETRY_TICKS, waiting);
            return;
        }
        ResidentSpawner.spawn(level, slot, tag(level, waiting.record(), slot))
                .ifPresentOrElse(entity -> slot.spawned(entity.getUUID()), () -> slot.refused(now));
        LandmarkSavedData.of(level).setDirty();
        if (slot.pending()) {
            queue.add(slot.due(), waiting);
        } else if (!slot.alive()) {
            Steadings.LOG.warn("Landmark '{}', slot '{}' at {}: '{}' could not spawn, so this slot stays empty for good. A resident "
                            + "with \"respawnSeconds\" is tried again, in landmarks generated after you add it.", waiting.record().type(),
                    slot.name(), LandmarkSavedData.blockPos(slot.marker()).toShortString(), slot.resident().entity());
        }
    }

    /** What a resident carries to find its slot again, wherever it has gone since. */
    private static CompoundTag tag(ServerLevel level, LandmarkRecord record, ResidentSlot slot) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", level.dimension().location().toString());
        tag.putString("type", record.type());
        tag.putLong("start", record.startChunk());
        tag.putIntArray("marker", new int[] {slot.marker().x(), slot.marker().y(), slot.marker().z()});
        return tag;
    }

    static void mark(Entity entity, CompoundTag tag) {
        entity.getPersistentData().put(TAG, tag);
    }

    private void died(LivingDeathEvent event) {
        Entity entity = event.getEntity();
        slotOf(entity, (waiting, data) -> {
            long now = entity.getServer().overworld().getGameTime();
            if (!waiting.slot().died(entity.getUUID(), now, !waiting.record().destroyed())) return;
            data.setDirty();
            if (waiting.slot().pending()) queue.add(waiting.slot().due(), waiting);
            Steadings.LOG.info("Resident of '{}', slot '{}', died", waiting.record().type(), waiting.slot().name());
        });
    }

    /** A villager that becomes a witch or a zombie villager is still the same resident. */
    private void converted(LivingConversionEvent.Post event) {
        Entity from = event.getEntity();
        Entity to = event.getOutcome();
        slotOf(from, (waiting, data) -> {
            if (!waiting.slot().converted(from.getUUID(), to.getUUID())) return;
            mark(to, from.getPersistentData().getCompound(TAG).copy());
            data.setDirty();
        });
    }

    private static void slotOf(Entity entity, BiConsumer<Waiting, LandmarkSavedData> action) {
        MinecraftServer server = entity.getServer();
        if (server == null || !entity.getPersistentData().contains(TAG)) return;
        CompoundTag tag = entity.getPersistentData().getCompound(TAG);
        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("dimension"));
        int[] marker = tag.getIntArray("marker");
        if (dimension == null || marker.length != 3) return;
        ServerLevel home = server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
        if (home == null) return;
        LandmarkSavedData data = LandmarkSavedData.of(home);
        data.index().get(tag.getString("type"), tag.getLong("start")).ifPresent(record ->
                record.slot(new Point(marker[0], marker[1], marker[2]))
                        .ifPresent(slot -> action.accept(new Waiting(home.dimension(), record, slot), data)));
    }
}
