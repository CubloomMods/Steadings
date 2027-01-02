package com.steadings.features.landmark.game.handlers;

import static com.steadings.core.constants.Constants.Generation.LAKE_SEARCH_CHUNKS;
import static com.steadings.core.constants.Constants.Landmark.MAX_KEEP_OUT_MARGIN;

import com.steadings.core.constants.Enums.KeepOut;
import com.steadings.features.landmark.domain.entities.BlockAreaEntity;
import com.steadings.features.landmark.domain.entities.KeptBoxEntity;
import com.steadings.features.landmark.game.structures.LandmarkStructure;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Says whether world generation would get into a landmark that keeps it out. It asks where
 * Minecraft has decided structures start, which does not depend on the order chunks are made in.
 */
public final class KeepOutHandler {
    /**
     * The landmark boxes that can reach what each chunk being generated writes, found once: ores
     * ask block by block. An entry goes when Minecraft drops its region.
     */
    private static final Map<WorldGenRegion, List<KeptBoxEntity>> NEARBY =
            Collections.synchronizedMap(new WeakHashMap<>());

    /** No instances: only static members. */
    private KeepOutHandler() {}

    /** Whether an ore block placed here would get into a landmark that keeps ores out. */
    public static boolean oreReachesLandmark(WorldGenLevel level, BlockPos pos) {
        return reachesLandmark(
                level, BlockAreaEntity.block(pos.getX(), pos.getY(), pos.getZ()), KeepOut.ORES);
    }

    /** Whether a lake asked for at this place would reach a landmark that keeps lakes out. */
    public static boolean lakeReachesLandmark(WorldGenLevel level, BlockPos origin) {
        return reachesLandmark(
                level,
                BlockAreaEntity.lake(origin.getX(), origin.getY(), origin.getZ()),
                KeepOut.LAKES);
    }

    /** Whether a spring placed here would get into a landmark that keeps springs out. */
    public static boolean springReachesLandmark(WorldGenLevel level, BlockPos pos) {
        return reachesLandmark(
                level, BlockAreaEntity.block(pos.getX(), pos.getY(), pos.getZ()), KeepOut.SPRINGS);
    }

    /** Whether an area would reach a landmark that keeps this kind out. */
    private static boolean reachesLandmark(
            WorldGenLevel level, BlockAreaEntity area, KeepOut kind) {
        List<KeptBoxEntity> boxes =
                level instanceof WorldGenRegion region
                        ? nearby(region)
                        : boxes(covered(level, area)).toList();
        // A plain loop: this runs for every block of every ore, and there is mostly nothing near.
        for (KeptBoxEntity box : boxes) {
            if (box.refuses(area, kind)) return true;
        }
        return false;
    }

    /** The boxes near a region's chunk, remembered for that region. */
    private static List<KeptBoxEntity> nearby(WorldGenRegion region) {
        List<KeptBoxEntity> known = NEARBY.get(region);
        if (known == null) {
            ChunkPos centre = region.getCenter();
            // Two chunks each way is more than anything generated from this chunk writes to.
            BlockAreaEntity written =
                    new BlockAreaEntity(
                            centre.getMinBlockX() - 32,
                            region.getMinBuildHeight(),
                            centre.getMinBlockZ() - 32,
                            centre.getMaxBlockX() + 32,
                            region.getMaxBuildHeight(),
                            centre.getMaxBlockZ() + 32);
            known =
                    boxes(around(region))
                            .filter(kept ->
                                    written.reaches(
                                            kept.box().minX(),
                                            kept.box().minY(),
                                            kept.box().minZ(),
                                            kept.box().maxX(),
                                            kept.box().maxY(),
                                            kept.box().maxZ(),
                                            MAX_KEEP_OUT_MARGIN))
                            .toList();
            NEARBY.put(region, known);
        }
        return known;
    }

    /** Every box of some landmarks. */
    private static Stream<KeptBoxEntity> boxes(Stream<StructureStart> starts) {
        return starts.flatMap(start ->
                start.getStructure() instanceof LandmarkStructure landmark
                        ? start.getPieces().stream()
                                .map(StructurePiece::getBoundingBox)
                                .map(box ->
                                        new KeptBoxEntity(
                                                new BlockAreaEntity(
                                                        box.minX(),
                                                        box.minY(),
                                                        box.minZ(),
                                                        box.maxX(),
                                                        box.maxY(),
                                                        box.maxZ()),
                                                landmark.keepOut()))
                        : Stream.empty());
    }

    /**
     * The landmarks starting within reach of the chunk being generated. Minecraft has the starts of
     * all those chunks ready, so a landmark is found however far its margin goes.
     */
    private static Stream<StructureStart> around(WorldGenRegion region) {
        ChunkPos centre = region.getCenter();
        return ChunkPos.rangeClosed(centre, LAKE_SEARCH_CHUNKS)
                .flatMap(chunk ->
                        region
                                .getChunk(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS)
                                .getAllStarts()
                                .values()
                                .stream())
                .filter(start ->
                        start.isValid() && start.getStructure() instanceof LandmarkStructure);
    }

    /**
     * Outside world generation, the landmarks recorded for the chunks the area covers, so that no
     * further chunk is loaded just to be asked.
     */
    private static Stream<StructureStart> covered(WorldGenLevel level, BlockAreaEntity area) {
        StructureManager structures = level.getLevel().structureManager();
        return ChunkPos.rangeClosed(
                        new ChunkPos(
                                (area.minX() - MAX_KEEP_OUT_MARGIN) >> 4,
                                (area.minZ() - MAX_KEEP_OUT_MARGIN) >> 4),
                        new ChunkPos(
                                (area.maxX() + MAX_KEEP_OUT_MARGIN) >> 4,
                                (area.maxZ() + MAX_KEEP_OUT_MARGIN) >> 4))
                .flatMap(chunk ->
                        structures
                                .startsForStructure(
                                        chunk, structure -> structure instanceof LandmarkStructure)
                                .stream());
    }
}
