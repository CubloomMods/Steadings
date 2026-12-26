package com.steadings.features.world.integration;

import static com.steadings.core.constants.InstanceConstants.ANCHOR_TOUCH_MARGIN;
import static com.steadings.core.constants.InstanceConstants.UNDERMINED_TICKS;

import com.steadings.Steadings;
import com.steadings.features.anchor.domain.AnchorSettings;
import com.steadings.features.anchor.domain.Contact;
import com.steadings.features.anchor.domain.RealSpots;
import com.steadings.features.anchor.domain.Touch;
import com.steadings.features.anchor.integration.AnchorInspector;
import com.steadings.features.anchor.integration.ContactHurt;
import com.steadings.features.anchor.integration.RealSpotsSync;
import com.steadings.features.instance.LandmarkRecord;
import com.steadings.features.instance.LandmarkSavedData;
import com.steadings.features.instance.RealAnchor;
import com.steadings.features.world.usecases.AnchorSpot;
import com.steadings.features.world.usecases.CheckRealAnchorParams;
import com.steadings.features.world.usecases.CheckRealAnchorUseCase;
import com.steadings.features.world.usecases.SettleFallenAnchorParams;
import com.steadings.features.world.usecases.SettleFallenAnchorUseCase;
import com.steadings.shared.ShortMemory;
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
import net.minecraft.world.level.block.Blocks;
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
public final class RealAnchors {
    private final CheckRealAnchorUseCase checkRealAnchor = new CheckRealAnchorUseCase();
    private final SettleFallenAnchorUseCase settleFallenAnchor = new SettleFallenAnchorUseCase();

    private final LandmarkEvents events;

    /** Who broke or blew up a block this tick, by the position. */
    private final Map<ResourceKey<Level>, Map<BlockPos, Entity>> culprits = new HashMap<>();

    /** Who took away what held an anchor up, a moment ago. */
    private final ShortMemory<GlobalPos, Entity> undermined = new ShortMemory<>(UNDERMINED_TICKS);

    /** Watches real anchors and reports their loss to the events. */
    public RealAnchors(LandmarkEvents events) {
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
            LandmarkSavedData data = LandmarkSavedData.of(level);
            List<LandmarkRecord> anchored = data.index().realLoaded();
            for (LandmarkRecord record : anchored) {
                RealAnchor real = record.real().orElseThrow();
                BlockPos pos = LandmarkSavedData.blockPos(record.anchor().orElseThrow());
                if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null)
                    continue;
                if (real.falling().isPresent()) continue;
                checkRealAnchor.execute(
                        new CheckRealAnchorParams(real, new Spot(level, data, pos, real)));
            }
            for (LandmarkRecord record : data.index().fallingAnchors())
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
        List<LandmarkRecord> loaded = LandmarkSavedData.of(level).index().realLoaded();
        Map<Long, AnchorSettings> spots = asked(loaded);
        Set<Long> changed = RealSpots.SERVER.set(level.dimension(), spots);
        if (changed.isEmpty()) return;
        Map<ChunkPos, Map<Long, AnchorSettings>> byChunk = new HashMap<>();
        for (long pos : changed) {
            if (level.isLoaded(BlockPos.of(pos))) RealSpotsSync.relight(level, pos);
            byChunk.put(new ChunkPos(BlockPos.of(pos)), new HashMap<>());
        }
        spots.forEach((pos, settings) -> {
            Map<Long, AnchorSettings> there = byChunk.get(new ChunkPos(BlockPos.of(pos)));
            if (there != null) there.put(pos, settings);
        });
        byChunk.forEach((chunk, there) -> RealSpotsSync.tell(level, chunk, there));
    }

    /** A chunk on its way to a player is followed by what is in it. */
    private void sent(ChunkWatchEvent.Sent event) {
        Map<Long, AnchorSettings> spots =
                asked(
                        LandmarkSavedData.of(event.getLevel())
                                .index()
                                .anchoredIn(event.getPos().toLong()));
        if (!spots.isEmpty())
            RealSpotsSync.tell(event.getPlayer(), event.getLevel(), event.getPos(), spots);
    }

    /**
     * The player is told to forget a chunk they no longer have, whatever was in it: their own
     * client does not say when it drops one that is already out of its reach.
     */
    private void unwatched(ChunkWatchEvent.UnWatch event) {
        RealSpotsSync.tell(event.getPlayer(), event.getLevel(), event.getPos(), Map.of());
    }

    /** Of these landmarks, the real anchors that have something to be asked by position. */
    private static Map<Long, AnchorSettings> asked(List<LandmarkRecord> records) {
        Map<Long, AnchorSettings> spots = new HashMap<>();
        for (LandmarkRecord record : records) {
            record.real()
                    .flatMap(RealAnchor::askedByPosition)
                    .ifPresent(settings ->
                            spots.put(
                                    LandmarkSavedData.blockPos(record.anchor().orElseThrow())
                                            .asLong(),
                                    settings));
        }
        return spots;
    }

    /**
     * A falling anchor whose entity stays missing though it would be found where it was last: a
     * crash saved the two apart. It is there, or on the first thing below; otherwise it is gone.
     * Nothing is judged, or loaded, while that chunk or its entities are not.
     */
    private void recover(ServerLevel level, LandmarkSavedData data, LandmarkRecord record) {
        RealAnchor real = record.real().orElseThrow();
        if (level.getEntity(real.falling().orElseThrow()) != null) {
            real.missed(false);
            return;
        }
        BlockPos where =
                LandmarkSavedData.blockPos(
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

    private void lost(ServerLevel level, BlockPos pos, Entity culprit) {
        lostTo(level, pos, LandmarkEvents.player(culprit));
    }

    private void lostTo(ServerLevel level, BlockPos pos, Optional<UUID> player) {
        events.removingAnchor(
                level,
                pos,
                player,
                () -> {
                    events.anchorLost(level, pos);
                    return null;
                });
    }

    /**
     * What the faces each thing touches do to it, the worst first, since a moment's safety follows
     * a hit.
     */
    private static void touch(ServerLevel level, BlockPos pos, RealAnchor real) {
        AnchorSettings settings = real.settings();
        if (!settings.hurts()) return;
        for (LivingEntity entity :
                level.getEntitiesOfClass(
                        LivingEntity.class, new AABB(pos).inflate(ANCHOR_TOUCH_MARGIN))) {
            VoxelShape shape =
                    level.getBlockState(pos)
                            .getCollisionShape(level, pos, CollisionContext.of(entity));
            AABB block = shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos);
            Touch.sides(box(entity.getBoundingBox()), box(block)).stream()
                    .map(settings.contact()::get)
                    .filter(Objects::nonNull)
                    .distinct()
                    .sorted(Comparator.comparingDouble(Contact::damage).reversed())
                    .forEach(contact -> ContactHurt.hurt(entity, contact));
        }
    }

    private static Touch.Box box(AABB box) {
        return new Touch.Box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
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
                    LandmarkSavedData data = LandmarkSavedData.of(level);
                    data.index()
                            .fall(
                                    record,
                                    falling.getUUID(),
                                    LandmarkSavedData.point(falling.blockPosition()));
                    record.real()
                            .orElseThrow()
                            .setOffBy(underminer(level, from).flatMap(LandmarkEvents::player));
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
        LandmarkSavedData data = LandmarkSavedData.of(level);
        data.index()
                .falling(falling.getUUID())
                .ifPresent(record -> {
                    record.real()
                            .orElseThrow()
                            .seenAt(LandmarkSavedData.point(falling.blockPosition()));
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
        LandmarkSavedData data = LandmarkSavedData.of(level);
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
                    lostTo(
                            level,
                            LandmarkSavedData.blockPos(record.anchor().orElseThrow()),
                            feller);
                });
    }

    /** Settles a fallen anchor, and reports its loss when it broke. */
    private void landed(
            ServerLevel level, LandmarkSavedData data, LandmarkRecord record, BlockPos where) {
        BlockPos start = LandmarkSavedData.blockPos(record.anchor().orElseThrow());
        // Read before the fall ends, which forgets who set it off.
        Optional<UUID> feller = record.real().orElseThrow().feller();
        boolean stands =
                settleFallenAnchor.execute(
                        new SettleFallenAnchorParams(
                                data.index(),
                                record,
                                id(level.getBlockState(where)),
                                LandmarkSavedData.point(where)));
        data.setDirty();
        if (!stands) lostTo(level, start, feller);
    }

    /** The game's side of one real anchor's place. */
    private final class Spot implements AnchorSpot {
        private final ServerLevel level;
        private final LandmarkSavedData data;
        private final BlockPos pos;
        private final RealAnchor real;

        private Spot(ServerLevel level, LandmarkSavedData data, BlockPos pos, RealAnchor real) {
            this.level = level;
            this.data = data;
            this.pos = pos;
            this.real = real;
        }

        @Override
        public String block() {
            return id(level.getBlockState(pos));
        }

        @Override
        public boolean place(String state) {
            return AnchorInspector.block(state)
                    .map(block ->
                            level.setBlock(
                                    pos, block, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE))
                    .orElse(false);
        }

        @Override
        public boolean movingPiston() {
            return level.getBlockState(pos).is(Blocks.MOVING_PISTON);
        }

        @Override
        public void touch() {
            RealAnchors.touch(level, pos, real);
        }

        @Override
        public void changed() {
            data.setDirty();
        }

        @Override
        public void lost() {
            RealAnchors.this.lost(
                    level, pos, culprit(level, pos).or(() -> underminer(level, pos)).orElse(null));
        }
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
                            .filter(stack -> !stack.is(Steadings.ANCHOR.get().asItem()))
                            .toList());
        } catch (RuntimeException broken) {
            // The table can be another mod's, which must not stop the server.
            Steadings.LOG.error(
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
    private static Optional<LandmarkRecord> at(ServerLevel level, BlockPos pos) {
        return LandmarkSavedData.of(level).index().realAt(LandmarkSavedData.point(pos));
    }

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

    private Optional<Entity> culprit(ServerLevel level, BlockPos pos) {
        return Optional.ofNullable(culprits.getOrDefault(level.dimension(), Map.of()).get(pos));
    }

    private Optional<Entity> underminer(ServerLevel level, BlockPos pos) {
        return undermined.recall(GlobalPos.of(level.dimension(), pos), level.getGameTime());
    }

    private static String id(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }
}
