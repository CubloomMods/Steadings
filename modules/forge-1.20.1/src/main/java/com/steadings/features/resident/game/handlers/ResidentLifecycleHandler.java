package com.steadings.features.resident.game.handlers;

import static com.steadings.core.constants.Constants.Log.LOG;
import static com.steadings.core.constants.Constants.Resident.RESIDENT_TAG;

import com.steadings.core.constants.Enums.LandmarkEventKind;
import com.steadings.features.landmark.domain.entities.LandmarkEventEntity;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.landmark.domain.entities.ResidentRefEntity;
import com.steadings.features.landmark.domain.repositories.LandmarkRepository;
import com.steadings.features.landmark.game.handlers.LandmarkReportHandler;
import com.steadings.features.resident.domain.calculators.AttackCalculator;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.features.resident.domain.usecases.FillSlotParams;
import com.steadings.features.resident.domain.usecases.FillSlotResult;
import com.steadings.features.resident.domain.usecases.FillSlotUseCase;
import com.steadings.features.resident.game.dtos.CarriedSlotDto;
import com.steadings.features.resident.game.dtos.SlotRefDto;
import com.steadings.features.resident.game.gateways.GameSlotGateway;
import com.steadings.shared.domain.entities.PointEntity;
import com.steadings.shared.domain.queues.DueQueue;
import com.steadings.shared.game.mappers.PlayerMapper;
import com.steadings.shared.game.mappers.PointMapper;
import com.steadings.shared.game.services.DimensionService;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Fills resident slots and hears of deaths. A slot ref for a resident is queued when the chunk of
 * its position loads or when its resident dies; if the chunk is gone by the time it is due, the
 * next load queues it again. Nothing is loaded and nothing is polled.
 */
public final class ResidentLifecycleHandler {

    /** The slots waiting for a resident, by due time. */
    /** The absorption of entities being attacked, until the damage is known. */
    private final Map<UUID, Float> shielded = new HashMap<>();

    private final DueQueue<SlotRefDto> queue = new DueQueue<>();

    /** Decides what a due slot does. */
    private final FillSlotUseCase fillSlot = new FillSlotUseCase();

    /** Where landmark events go. */
    private final LandmarkReportHandler events;

    /** The landmarks of each dimension. */
    private final Function<ServerLevel, LandmarkRepository> repositories;

    /** Fills resident slots and reports attacks and deaths to the events. */
    public ResidentLifecycleHandler(
            LandmarkReportHandler events, Function<ServerLevel, LandmarkRepository> repositories) {
        this.repositories = repositories;
        this.events = events;
    }

    /** Listens for deaths, conversions, damage and server ticks. */
    public void register(IEventBus bus) {
        // Last, so that a death another mod cancels is never counted.
        bus.addListener(EventPriority.LOWEST, this::died);
        bus.addListener(this::converted);
        bus.addListener(EventPriority.LOWEST, this::attacked);
        bus.addListener(this::damaged);
        new ResidentPolicyHandler(this::held).register(bus);
        bus.addListener(this::tick);
        bus.addListener((ServerStoppedEvent event) -> queue.clear());
        bus.addListener((ServerStoppedEvent event) -> shielded.clear());
    }

    /**
     * Queues the slots of a landmark that wait for a resident and have their position in this
     * chunk.
     */
    public void chunkLoaded(ServerLevel level, LandmarkRecordEntity record, long chunk) {
        record.slots().stream()
                .filter(slot -> slot.pending() && slot.position().chunk() == chunk)
                .forEach(slot ->
                        queue.add(slot.due(), new SlotRefDto(level.dimension(), record, slot)));
    }

    /** Fills the slots that are due. */
    private void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        for (var next = queue.poll(now); next.isPresent(); next = queue.poll(now))
            fill(server, next.get(), now);
    }

    /** Fills a due slot and queues it again when it should be looked at later. */
    private void fill(MinecraftServer server, SlotRefDto ref, long now) {
        ServerLevel level = server.getLevel(ref.dimension());
        if (level == null) return;
        ResidentSlotEntity slot = ref.slot();
        FillSlotResult result =
                fillSlot.execute(
                        new FillSlotParams(
                                slot,
                                ref.record().destroyed(),
                                now,
                                new GameSlotGateway(level, ref, repositories)));
        result.again().ifPresent(due -> queue.add(due, ref));
        if (result.gaveUp()) {
            LOG.warn(
                    "Landmark '{}', slot '{}' at {}: '{}' could not spawn, so this slot stays empty for good. A resident "
                            + "with \"respawnSeconds\" is tried again, in landmarks generated after you add it.",
                    ref.record().type(),
                    slot.name(),
                    PointMapper.blockPos(slot.position()).toShortString(),
                    slot.resident().entity());
        }
    }

    /** What a resident carries to find its slot again, wherever it has gone since. */
    public static CompoundTag tag(
            ServerLevel level, LandmarkRecordEntity record, ResidentSlotEntity slot) {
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
    public static void mark(Entity entity, CompoundTag tag) {
        entity.getPersistentData().put(RESIDENT_TAG, tag);
    }

    /**
     * After the health is gone and before any death: a hit that was cancelled, blocked or too soon
     * after another never gets here.
     */
    private void attacked(LivingAttackEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.getAbsorptionAmount() > 0)
            shielded.put(entity.getUUID(), entity.getAbsorptionAmount());
    }

    private void damaged(LivingDamageEvent event) {
        Entity entity = event.getEntity();
        Entity culprit = event.getSource().getEntity();
        if (PlayerMapper.player(culprit).isEmpty()
                || !AttackCalculator.counts(
                        event.getAmount(),
                        absorbed(event.getEntity()),
                        event.getSource().is(DamageTypes.THORNS))) return;
        held(entity)
                .filter(ref -> ref.slot().alive())
                .ifPresent(ref -> publish(LandmarkEventKind.ATTACKED, ref, entity, culprit));
    }

    /** Records a resident's death and queues its replacement. */
    /** How much of the last hit the entity's absorption took: Forge's event does not say. */
    private float absorbed(LivingEntity entity) {
        Float before = shielded.remove(entity.getUUID());
        return before == null ? 0 : before - entity.getAbsorptionAmount();
    }

    private void died(LivingDeathEvent event) {
        Entity entity = event.getEntity();
        slotOf(entity)
                .ifPresent(carried -> {
                    SlotRefDto ref = carried.ref();
                    long now = entity.getServer().overworld().getGameTime();
                    if (!ref.slot().died(entity.getUUID(), now, !ref.record().destroyed())) return;
                    carried.data().setDirty();
                    if (ref.slot().pending()) queue.add(ref.slot().due(), ref);
                    LOG.info(
                            "Resident of '{}', slot '{}', died",
                            ref.record().type(),
                            ref.slot().name());
                    // A destroyed landmark reports too: what its residents go through after that
                    // may still matter.
                    publish(LandmarkEventKind.DIED, ref, entity, event.getSource().getEntity());
                });
    }

    /** Publishes what happened to a resident. */
    private void publish(LandmarkEventKind kind, SlotRefDto ref, Entity resident, Entity culprit) {
        ResidentSlotEntity slot = ref.slot();
        events.publish(
                resident.getServer(),
                new LandmarkEventEntity(
                        kind,
                        ref.dimension().location().toString(),
                        ref.record().type(),
                        ref.record().startChunk(),
                        Optional.of(
                                new ResidentRefEntity(
                                        slot.name(), slot.position(), resident.getUUID())),
                        PlayerMapper.player(culprit),
                        ref.record().destroyed()));
    }

    /** A villager that becomes a witch or a zombie villager is still the same resident. */
    private void converted(LivingConversionEvent.Post event) {
        Entity from = event.getEntity();
        Entity to = event.getOutcome();
        slotOf(from)
                .ifPresent(carried -> {
                    SlotRefDto ref = carried.ref();
                    if (!ref.slot().converted(from.getUUID(), to.getUUID(), to.isAddedToWorld()))
                        return;
                    events.withdrawDeath(from.getUUID());
                    mark(to, from.getPersistentData().getCompound(RESIDENT_TAG).copy());
                    ResidentPolicyHandler.setUp(to, ref);
                    carried.data().setDirty();
                });
    }

    /** The slot an entity holds right now: carrying the data of one is not enough. */
    private Optional<SlotRefDto> held(Entity entity) {
        return slotOf(entity)
                .map(CarriedSlotDto::ref)
                .filter(ref -> ref.slot().occupant().filter(entity.getUUID()::equals).isPresent());
    }

    /** The slot an entity's data names, whether or not it still holds it. */
    private Optional<CarriedSlotDto> slotOf(Entity entity) {
        MinecraftServer server = entity.getServer();
        if (server == null || !entity.getPersistentData().contains(RESIDENT_TAG))
            return Optional.empty();
        CompoundTag tag = entity.getPersistentData().getCompound(RESIDENT_TAG);
        int[] saved = tag.getIntArray("marker");
        Optional<ServerLevel> found = DimensionService.level(server, tag.getString("dimension"));
        if (found.isEmpty() || saved.length != 3) return Optional.empty();
        ServerLevel home = found.get();
        LandmarkRepository data = repositories.apply(home);
        return data.index()
                .get(tag.getString("type"), tag.getLong("start"))
                .flatMap(record ->
                        record.slot(
                                        tag.getString("slot"),
                                        new PointEntity(saved[0], saved[1], saved[2]))
                                .map(slot ->
                                        new CarriedSlotDto(
                                                new SlotRefDto(home.dimension(), record, slot),
                                                data)));
    }
}
