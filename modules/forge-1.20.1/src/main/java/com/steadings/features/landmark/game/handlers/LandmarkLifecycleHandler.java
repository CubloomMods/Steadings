package com.steadings.features.landmark.game.handlers;

import static com.steadings.core.constants.Constants.Log.LOG;
import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.steadings.features.anchor.AnchorSlice;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.domain.entities.RealAnchorEntity;
import com.steadings.features.anchor.game.mappers.AnchorSettingsMapper;
import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;
import com.steadings.features.landmark.domain.entities.GuardedAreaEntity;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.landmark.game.elements.ResidentElement;
import com.steadings.features.resident.game.handlers.ResidentLifecycleHandler;
import com.steadings.shared.domain.entities.PointEntity;
import com.steadings.shared.game.mappers.PointMapper;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Hands generated structures to the landmark state. A chunk load only queues the chunk, as the
 * world must not be touched from that event; the next tick registers its landmarks, confirms its
 * anchors and passes its waiting resident slots on.
 */
public final class LandmarkLifecycleHandler {
    /** The loaded chunks waiting to be handled, by dimension. */
    private final Map<ResourceKey<Level>, LongLinkedOpenHashSet> loaded = new HashMap<>();

    /** Landmarks that could not be recorded, so that each is reported once and not tried again. */
    private final Set<String> failed = new HashSet<>();

    /** The resident slots' lifecycle. */
    private final ResidentLifecycleHandler residents;

    /** Where landmark events go. */
    private final LandmarkEventHandler events;

    /** Hands new landmarks to the residents and reports destruction to the events. */
    public LandmarkLifecycleHandler(
            ResidentLifecycleHandler residents, LandmarkEventHandler events) {
        this.residents = residents;
        this.events = events;
    }

    /** Listens for chunk loading and server ticks. */
    public void register(IEventBus bus) {
        bus.addListener(this::chunkLoaded);
        bus.addListener(this::chunkUnloaded);
        bus.addListener(this::tick);
        bus.addListener((ServerStoppedEvent event) -> {
            loaded.clear();
            failed.clear();
        });
    }

    /** Only queues the chunk: the world may not be read safely while it loads. */
    private void chunkLoaded(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        loaded.computeIfAbsent(level.dimension(), dimension -> new LongLinkedOpenHashSet())
                .add(event.getChunk().getPos().toLong());
    }

    /** Tells the landmark state that a chunk is gone. */
    private void chunkUnloaded(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        SavedLandmarkRepository.of(level).index().chunkUnloaded(event.getChunk().getPos().toLong());
    }

    /** Registers the landmarks that start in the chunks queued since the last tick. */
    private void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        loaded.forEach((dimension, chunks) -> {
            ServerLevel level = event.getServer().getLevel(dimension);
            if (level == null || chunks.isEmpty()) {
                chunks.clear();
                return;
            }
            for (long key : chunks.toLongArray()) {
                LevelChunk chunk =
                        level.getChunkSource().getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key));
                // Still being promoted: try again. Unloaded meanwhile: its next load queues it
                // again.
                if (chunk == null
                        && level.getChunkSource().hasChunk(ChunkPos.getX(key), ChunkPos.getZ(key)))
                    continue;
                chunks.remove(key);
                if (chunk != null) handle(level, chunk);
            }
        });
    }

    /** Registers the landmarks of a chunk and confirms what is in it. */
    private void handle(ServerLevel level, LevelChunk chunk) {
        chunk.getAllStarts().values().forEach(start -> register(level, start));
        SavedLandmarkRepository data = SavedLandmarkRepository.of(level);
        data.index().chunkLoaded(chunk.getPos().toLong());
        data.index()
                .anchoredIn(chunk.getPos().toLong())
                .forEach(record -> confirm(level, chunk, record));
        data.index()
                .withResidentsIn(chunk.getPos().toLong())
                .forEach(record -> residents.chunkLoaded(level, record, chunk.getPos().toLong()));
    }

    /**
     * An anchor that is gone without Minecraft having said so (edited by a tool, or removed before
     * the landmark was known).
     */
    private void confirm(ServerLevel level, LevelChunk chunk, LandmarkRecordEntity record) {
        if (record.real().isPresent()) return; // RealAnchorHandler looks after these.
        BlockPos anchor = PointMapper.blockPos(record.anchor().orElseThrow());
        if (!chunk.getBlockState(anchor).is(AnchorSlice.ANCHOR.get()))
            events.anchorLost(level, anchor);
    }

    /** Records a generated structure as a landmark, unless it is not ours or is already known. */
    private void register(ServerLevel level, StructureStart start) {
        if (!start.isValid()) return;
        ResourceLocation type =
                level.registryAccess()
                        .registryOrThrow(Registries.STRUCTURE)
                        .getKey(start.getStructure());
        if (type == null || !type.getNamespace().equals(MOD_ID)) return;
        SavedLandmarkRepository data = SavedLandmarkRepository.of(level);
        long startChunk = start.getChunkPos().toLong();
        if (data.index().get(type.toString(), startChunk).isPresent()
                || data.holdsUnreadable(type.toString(), startChunk)) return;
        for (StructurePiece piece : start.getPieces()) {
            if (piece instanceof PoolElementStructurePiece element
                    && element.getElement() instanceof ResidentElement residents) {
                String key = level.dimension().location() + " " + type + " " + start.getChunkPos();
                if (failed.contains(key)) return;
                try {
                    register(level, data, type.toString(), startChunk, element, residents);
                } catch (RuntimeException broken) {
                    // A template can hold another mod's content, which must not stop the server.
                    failed.add(key);
                    LOG.error(
                            "Could not record the landmark '{}' in chunk {}, so it has no residents"
                                    + " or anchor until the server starts again",
                            type,
                            start.getChunkPos(),
                            broken);
                }
                return;
            }
        }
    }

    /** The area of a new landmark in which no monster is to spawn. */
    private static GuardedAreaEntity guarded(PoolElementStructurePiece piece, int margin) {
        BoundingBox box = piece.getBoundingBox();
        return GuardedAreaEntity.around(
                new PointEntity(box.minX(), box.minY(), box.minZ()),
                new PointEntity(box.maxX(), box.maxY(), box.maxZ()),
                margin);
    }

    /** Builds the record of a new landmark from its structure piece: anchor, slots and rules. */
    private void register(
            ServerLevel level,
            SavedLandmarkRepository data,
            String type,
            long startChunk,
            PoolElementStructurePiece piece,
            ResidentElement element) {
        Optional<BlockPos> anchor =
                element.anchorPosition(piece.getPosition(), piece.getRotation());
        BlockPos position = anchor.orElseGet(() -> piece.getBoundingBox().getCenter());
        LandmarkRecordEntity record =
                new LandmarkRecordEntity(
                        type,
                        startChunk,
                        PointMapper.point(position),
                        anchor.map(PointMapper::point),
                        false,
                        element.slots(piece.getPosition(), piece.getRotation()),
                        SavedLandmarkRepository.reactions(type, element.reactions()));
        element.templateId().ifPresent(id -> record.builtFrom(id.toString()));
        element.noMonsterSpawns().ifPresent(margin -> record.guard(guarded(piece, margin)));
        // Its walls turn with the building, as its block does.
        AnchorSettingsEntity written = element.anchor();
        // A kept block is named from here on, as if the file had named it.
        if (written.keepsBlock()) {
            written =
                    element.keptBlock(
                                    level.getStructureManager(),
                                    level.holderLookup(Registries.BLOCK))
                            .map(BlockStateParser::serialize)
                            .map(written::withBlock)
                            .orElseGet(() -> {
                                LOG.warn(
                                        "Landmark '{}': no block to keep at the anchor's position, so it has a plain anchor's settings",
                                        type);
                                return element.anchor().withoutBlock();
                            });
        }
        AnchorSettingsEntity settings = written.turned(piece.getRotation().ordinal());
        if (anchor.isPresent() && !settings.isEmpty()) {
            String block =
                    settings.block()
                            .map(named -> named.split("\\[")[0])
                            .orElseGet(() -> AnchorSlice.ANCHOR.getId().toString());
            RealAnchorEntity real =
                    new RealAnchorEntity(settings, block, Optional.empty(), Optional.empty());
            // World generation goes on after the building: an ore vein can take the anchor's spot.
            settings.block()
                    .flatMap(AnchorSettingsMapper::block)
                    .map(state -> state.rotate(piece.getRotation()))
                    .ifPresent(state -> real.toPlace(BlockStateParser.serialize(state)));
            record.anchoredBy(real);
        }
        data.index().register(record);
        data.setDirty();
        LOG.info(
                "Landmark '{}' registered at {} from template '{}', rotation {}",
                type,
                position.toShortString(),
                element.templateId().map(ResourceLocation::toString).orElse("?"),
                piece.getRotation());
        // Its anchor may be in a chunk that was loaded and handled earlier.
        anchor.ifPresent(pos -> {
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk != null) confirm(level, chunk, record);
        });
        // Likewise its residents.
        record.slots().stream()
                .mapToLong(slot -> slot.position().chunk())
                .distinct()
                .filter(chunk ->
                        level.getChunkSource()
                                        .getChunkNow(ChunkPos.getX(chunk), ChunkPos.getZ(chunk))
                                != null)
                .forEach(chunk -> residents.chunkLoaded(level, record, chunk));
    }
}
