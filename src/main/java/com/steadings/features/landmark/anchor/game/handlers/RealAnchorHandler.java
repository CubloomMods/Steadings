package com.steadings.features.landmark.anchor.game.handlers;

import static com.steadings.core.constants.Constants.Instance.ANCHOR_TOUCH_MARGIN;
import static com.steadings.core.constants.Constants.Instance.UNDERMINED_TICKS;
import static com.steadings.core.constants.Constants.Log.LOG;

import com.steadings.features.anchor.AnchorSlice;
import com.steadings.features.anchor.domain.calculators.TouchCalculator;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.domain.entities.ContactEntity;
import com.steadings.features.anchor.domain.entities.RealAnchorEntity;
import com.steadings.features.anchor.domain.entities.TouchBoxEntity;
import com.steadings.features.anchor.domain.states.RealSpotState;
import com.steadings.features.anchor.domain.usecases.CheckRealAnchorParams;
import com.steadings.features.anchor.domain.usecases.CheckRealAnchorUseCase;
import com.steadings.features.anchor.game.handlers.ContactHandler;
import com.steadings.features.anchor.game.handlers.RealSpotSyncHandler;
import com.steadings.features.landmark.anchor.domain.usecases.SettleFallenAnchorParams;
import com.steadings.features.landmark.anchor.domain.usecases.SettleFallenAnchorUseCase;
import com.steadings.features.landmark.anchor.game.gateways.GameAnchorSpotGateway;
import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.landmark.game.handlers.LandmarkEventHandler;
import com.steadings.shared.domain.caches.ShortMemoryCache;
import com.steadings.shared.game.mappers.PointMapper;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Looks after anchors that are ordinary blocks. Such a block says nothing when it goes, so each
 * standing one is looked at every tick its chunk is loaded: one block for each. Events only say who
 * was responsible, follow it when it falls and add what its landmark asks of it.
 */
public final class RealAnchorHandler {
    /** Checks that an anchor's block is still allowed. */
    private final CheckRealAnchorUseCase checkRealAnchor = new CheckRealAnchorUseCase();

    /** Settles an anchor that fell and came down. */
    private final SettleFallenAnchorUseCase settleFallenAnchor = new SettleFallenAnchorUseCase();

    /** Where landmark events go. */
    private final LandmarkEventHandler events;

    /** Who broke or blew up a block this tick, by the position. */
    private final Map<ResourceKey<Level>, Map<BlockPos, Entity>> culprits = new HashMap<>();

    /** Who took away what held an anchor up, a moment ago. */
    private final ShortMemoryCache<GlobalPos, Entity> undermined =
            new ShortMemoryCache<>(UNDERMINED_TICKS);

    /** Watches real anchors and reports their loss to the events. */
    public RealAnchorHandler(LandmarkEventHandler events) {
        this.events = events;
    }

    /** Listens for everything that can take, move or touch a real anchor. */
    public void register(IEventBus bus) {
        bus.addListener(this::tick);
        bus.addListener(EventPriority.LOWEST, this::broken);
        bus.addListener(EventPriority.LOWEST, this::exploded);
        bus.addListener(this::piston);
        bus.addListener(this::joined);
        bus.addListener(this::left);
        bus.addListener(this::moved);
        bus.addListener(this::sent);
        bus.addListener(this::unwatched);
        bus.addListener(this::drops);
        bus.addListener(this::damaged);
        bus.addListener((ServerStoppedEvent event) -> {
            culprits.clear();
            undermined.clear();
        });
    }

    /** Each tick, checks what became of every real anchor in a loaded chunk. */
    private void tick(ServerTickEvent.Post event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            SavedLandmarkRepository data = SavedLandmarkRepository.of(level);
            List<LandmarkRecordEntity> anchored = data.index().realLoaded();
            for (LandmarkRecordEntity record : anchored) {
                RealAnchorEntity real = record.real().orElseThrow();
                BlockPos pos = PointMapper.blockPos(record.anchor().orElseThrow());
                if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null)
                    continue;
                if (real.falling().isPresent()) continue;
                checkRealAnchor.execute(
                        new CheckRealAnchorParams(
                                real, new GameAnchorSpotGateway(this, level, data, pos, real)));
            }
            for (LandmarkRecordEntity record : data.index().fallingAnchors())
                recover(level, data, record);
        }
        culprits.clear();
        undermined.forgetOld(
                event.getServer().overworld().getGameTime()); // Every dimension has the same time.
        for (ServerLevel level : event.getServer().getAllLevels()) spots(level);
    }

    /**
     * Tells the mixins where this dimension's real anchors are that need them, relights what
     * changed and tells who sees it.
     */
    private static void spots(ServerLevel level) {
        List<LandmarkRecordEntity> loaded = SavedLandmarkRepository.of(level).index().realLoaded();
        Map<Long, AnchorSettingsEntity> spots = asked(loaded);
        Set<Long> changed = RealSpotState.SERVER.set(level.dimension(), spots);
        if (changed.isEmpty()) return;
        Map<ChunkPos, Map<Long, AnchorSettingsEntity>> byChunk = new HashMap<>();
        for (long pos : changed) {
            if (level.isLoaded(BlockPos.of(pos))) RealSpotSyncHandler.relight(level, pos);
            byChunk.put(new ChunkPos(BlockPos.of(pos)), new HashMap<>());
        }
        spots.forEach((pos, settings) -> {
            Map<Long, AnchorSettingsEntity> there = byChunk.get(new ChunkPos(BlockPos.of(pos)));
            if (there != null) there.put(pos, settings);
        });
        byChunk.forEach((chunk, there) -> RealSpotSyncHandler.tell(level, chunk, there));
    }

    /** A chunk on its way to a player is followed by what is in it. */
    private void sent(ChunkWatchEvent.Sent event) {
        Map<Long, AnchorSettingsEntity> spots =
                asked(
                        SavedLandmarkRepository.of(event.getLevel())
                                .index()
                                .anchoredIn(event.getPos().toLong()));
        if (!spots.isEmpty())
            RealSpotSyncHandler.tell(event.getPlayer(), event.getLevel(), event.getPos(), spots);
    }

    /**
     * The player is told to forget a chunk they no longer have, whatever was in it: their own
     * client does not say when it drops one that is already out of its reach.
     */
    private void unwatched(ChunkWatchEvent.UnWatch event) {
        RealSpotSyncHandler.tell(event.getPlayer(), event.getLevel(), event.getPos(), Map.of());
    }

    /** Of these landmarks, the real anchors that have something to be asked by position. */
    private static Map<Long, AnchorSettingsEntity> asked(List<LandmarkRecordEntity> records) {
        Map<Long, AnchorSettingsEntity> spots = new HashMap<>();
        for (LandmarkRecordEntity record : records) {
            record.real()
                    .flatMap(RealAnchorEntity::askedByPosition)
                    .ifPresent(settings ->
                            spots.put(
                                    PointMapper.blockPos(record.anchor().orElseThrow()).asLong(),
                                    settings));
        }
        return spots;
    }

    /**
     * A falling anchor whose entity stays missing though it would be found where it was last: a
     * crash saved the two apart. It is there, or on the first thing below; otherwise it is gone.
     * Nothing is judged, or loaded, while that chunk or its entities are not.
     */
    private void recover(
            ServerLevel level, SavedLandmarkRepository data, LandmarkRecordEntity record) {
        RealAnchorEntity real = record.real().orElseThrow();
        if (level.getEntity(real.falling().orElseThrow()) != null) {
            real.missed(false);
            return;
        }
        BlockPos where =
                PointMapper.blockPos(
                        real.fallingAt().orElseGet(() -> record.anchor().orElseThrow()));
        boolean readable =
                level.getChunkSource().getChunkNow(where.getX() >> 4, where.getZ() >> 4) != null
                        && level.areEntitiesLoaded(ChunkPos.asLong(where));
        if (!real.missed(readable)) return;
        if (level.getBlockState(where).isAir()) {
            do {
                where = where.below();
            } while (where.getY() > level.getMinBuildHeight()
                    && level.getBlockState(where).isAir());
        }
        landed(level, data, record, where);
    }

    /** Reports an anchor lost, naming the responsible player if known. */
    public void lostTo(ServerLevel level, BlockPos pos, Optional<UUID> player) {
        events.removingAnchor(
                level,
                pos,
                player,
                () -> {
                    events.anchorLost(level, pos);
                    return true;
                });
    }

    /**
     * What the faces each thing touches do to it, the worst first, since a moment's safety follows
     * a hit.
     */
    public static void touch(ServerLevel level, BlockPos pos, RealAnchorEntity real) {
        AnchorSettingsEntity settings = real.settings();
        if (!settings.hurts()) return;
        for (LivingEntity entity :
                level.getEntitiesOfClass(
                        LivingEntity.class, new AABB(pos).inflate(ANCHOR_TOUCH_MARGIN))) {
            VoxelShape shape =
                    level.getBlockState(pos)
                            .getCollisionShape(level, pos, CollisionContext.of(entity));
            AABB block = shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos);
            TouchCalculator.sides(box(entity.getBoundingBox()), box(block)).stream()
                    .map(settings.contact()::get)
                    .filter(Objects::nonNull)
                    .distinct()
                    .sorted(Comparator.comparingDouble(ContactEntity::damage).reversed())
                    .forEach(contact -> ContactHandler.hurt(entity, contact));
        }
    }

    /** A game box as a plain one. */
    private static TouchBoxEntity box(AABB box) {
        return new TouchBoxEntity(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    /** Names the player who broke an anchor, or the block under one. */
    private void broken(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        blame(level, event.getPos(), event.getPlayer());
        undermine(level, event.getPos().above(), event.getPlayer());
    }

    /** Names who is behind an explosion that takes an anchor or its support. */
    private void exploded(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity source = event.getExplosion().getIndirectSourceEntity();
        if (source != null) {
            for (BlockPos pos : event.getAffectedBlocks()) {
                blame(level, pos, source);
                undermine(level, pos.above(), source);
            }
        }
        // A written loot table is for a blown up anchor too, so such a block is taken out of the
        // explosion's hands.
        for (BlockPos pos : List.copyOf(event.getAffectedBlocks())) {
            at(level, pos)
                    .flatMap(record -> record.real().orElseThrow().settings().drops())
                    .ifPresent(table -> {
                        BlockState state = level.getBlockState(pos);
                        spoils(level, pos, state, ItemStack.EMPTY, null, table)
                                .ifPresent(stacks -> {
                                    event.getAffectedBlocks().remove(pos);
                                    stacks.forEach(stack -> Block.popResource(level, pos, stack));
                                    level.removeBlock(pos, false);
                                });
                    });
        }
    }

    /** Pistons cannot move the anchor block, and so not a real anchor either. */
    private void piston(PistonEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var resolver = event.getStructureHelper();
        if (resolver == null || !resolver.resolve()) return;
        boolean moves =
                resolver.getToPush().stream().anyMatch(pos -> at(level, pos).isPresent())
                        || resolver.getToDestroy().stream()
                                .anyMatch(pos -> at(level, pos).isPresent());
        if (moves) event.setCanceled(true);
    }

    /** Sand and the like become an entity to fall; the landmark goes with it. */
    private void joined(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof FallingBlockEntity falling)
                || event.loadedFromDisk()) {
            return;
        }
        BlockPos from = falling.getStartPos();
        at(level, from)
                .filter(record ->
                        record.real().orElseThrow().block().equals(id(falling.getBlockState())))
                .ifPresent(record -> {
                    SavedLandmarkRepository data = SavedLandmarkRepository.of(level);
                    data.index()
                            .fall(
                                    record,
                                    falling.getUUID(),
                                    PointMapper.point(falling.blockPosition()));
                    record.real()
                            .orElseThrow()
                            .setOffBy(
                                    underminer(level, from).flatMap(LandmarkEventHandler::player));
                    data.setDirty();
                });
    }

    /**
     * Keeps where a falling anchor is. This only marks the state changed: Minecraft writes it with
     * its own next save.
     */
    private void moved(EntityEvent.EnteringSection event) {
        if (!(event.getEntity() instanceof FallingBlockEntity falling)
                || !(falling.level() instanceof ServerLevel level)) return;
        SavedLandmarkRepository data = SavedLandmarkRepository.of(level);
        data.index()
                .falling(falling.getUUID())
                .ifPresent(record -> {
                    record.real().orElseThrow().seenAt(PointMapper.point(falling.blockPosition()));
                    data.setDirty();
                });
    }

    /**
     * A falling anchor that is gone for good either stands where it came down or broke; through a
     * portal, it has left its landmark.
     */
    private void left(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof FallingBlockEntity falling)) return;
        Entity.RemovalReason reason = falling.getRemovalReason();
        boolean away = reason == Entity.RemovalReason.CHANGED_DIMENSION;
        if (reason == null || !away && !reason.shouldDestroy())
            return; // Unloaded: it falls on when it is loaded again.
        SavedLandmarkRepository data = SavedLandmarkRepository.of(level);
        data.index()
                .falling(falling.getUUID())
                .ifPresent(record -> {
                    if (!away) {
                        landed(level, data, record, falling.blockPosition());
                        return;
                    }
                    Optional<UUID> feller = record.real().orElseThrow().feller();
                    data.index().land(record);
                    data.setDirty();
                    lostTo(level, PointMapper.blockPos(record.anchor().orElseThrow()), feller);
                });
    }

    /** Settles a fallen anchor, and reports its loss when it broke. */
    private void landed(
            ServerLevel level,
            SavedLandmarkRepository data,
            LandmarkRecordEntity record,
            BlockPos where) {
        BlockPos start = PointMapper.blockPos(record.anchor().orElseThrow());
        // Read before the fall ends, which forgets who set it off.
        Optional<UUID> feller = record.real().orElseThrow().feller();
        boolean stands =
                settleFallenAnchor.execute(
                        new SettleFallenAnchorParams(
                                data.index(),
                                record,
                                id(level.getBlockState(where)),
                                PointMapper.point(where)));
        data.setDirty();
        if (!stands) lostTo(level, start, feller);
    }

    /** Replaces the drops of an anchor that names its own loot table. */
    private void drops(BlockDropsEvent event) {
        ServerLevel level = event.getLevel();
        Optional<String> table =
                at(level, event.getPos())
                        .flatMap(record -> record.real().orElseThrow().settings().drops());
        if (table.isEmpty()) return;
        Optional<List<ItemStack>> rolled =
                spoils(
                        level,
                        event.getPos(),
                        event.getState(),
                        event.getTool(),
                        event.getBreaker(),
                        table.get());
        if (rolled.isEmpty()) return;
        event.getDrops().clear();
        event.setDroppedExperience(0);
        rolled.get()
                .forEach(stack ->
                        event.getDrops()
                                .add(
                                        new ItemEntity(
                                                level,
                                                event.getPos().getX() + 0.5,
                                                event.getPos().getY() + 0.5,
                                                event.getPos().getZ() + 0.5,
                                                stack)));
    }

    /**
     * What a landmark's loot table gives for its anchor, which never includes the anchor block.
     * Empty when the table could not be rolled, so that the block keeps its own drops.
     */
    private static Optional<List<ItemStack>> spoils(
            ServerLevel level,
            BlockPos pos,
            BlockState state,
            ItemStack tool,
            Entity breaker,
            String table) {
        try {
            LootParams params =
                    new LootParams.Builder(level)
                            .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                            .withParameter(LootContextParams.BLOCK_STATE, state)
                            .withParameter(LootContextParams.TOOL, tool)
                            .withOptionalParameter(LootContextParams.THIS_ENTITY, breaker)
                            .create(LootContextParamSets.BLOCK);
            return Optional.of(
                    level
                            .getServer()
                            .reloadableRegistries()
                            .getLootTable(
                                    ResourceKey.create(
                                            Registries.LOOT_TABLE, ResourceLocation.parse(table)))
                            .getRandomItems(params)
                            .stream()
                            .filter(stack -> !stack.is(AnchorSlice.ANCHOR.get().asItem()))
                            .toList());
        } catch (RuntimeException broken) {
            // The table can be another mod's, which must not stop the server.
            LOG.error(
                    "Could not roll the loot table '{}' for the anchor at {}",
                    table,
                    pos.toShortString(),
                    broken);
            return Optional.empty();
        }
    }

    /**
     * Something written for the top takes the place of a magma block's burn, and "none" takes it
     * away.
     */
    private void damaged(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(DamageTypes.HOT_FLOOR)
                || !(event.getEntity().level() instanceof ServerLevel level)) return;
        BlockPos below = event.getEntity().getOnPosLegacy();
        boolean replaced =
                at(level, below)
                        .map(record -> record.real().orElseThrow().settings().replacesBurn())
                        .orElse(false);
        if (replaced) event.setCanceled(true);
    }

    /** The standing landmark whose real anchor is at a position. */
    private static Optional<LandmarkRecordEntity> at(ServerLevel level, BlockPos pos) {
        return SavedLandmarkRepository.of(level).index().realAt(PointMapper.point(pos));
    }

    /** Remembers who is about to remove the block at a position. */
    private void blame(ServerLevel level, BlockPos pos, Entity culprit) {
        culprits.computeIfAbsent(level.dimension(), dimension -> new HashMap<>())
                .put(pos.immutable(), culprit);
    }

    /** Remembers who took an anchor's support, for the fall that may follow. */
    private void undermine(ServerLevel level, BlockPos anchor, Entity culprit) {
        if (at(level, anchor).isEmpty()) return;
        undermined.note(
                GlobalPos.of(level.dimension(), anchor.immutable()), culprit, level.getGameTime());
    }

    /** Who was noted as removing the block at a position. */
    public Optional<Entity> culprit(ServerLevel level, BlockPos pos) {
        return Optional.ofNullable(culprits.getOrDefault(level.dimension(), Map.of()).get(pos));
    }

    /** Who recently dug out what held the block up. */
    public Optional<Entity> underminer(ServerLevel level, BlockPos pos) {
        return undermined.recall(GlobalPos.of(level.dimension(), pos), level.getGameTime());
    }

    /** The registry id of a block. */
    public static String id(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }
}
