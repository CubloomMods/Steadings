package com.steadings.features.landmark.game.handlers;

import static com.steadings.core.constants.Constants.Generation.LAKE_SEARCH_CHUNKS;

import com.steadings.features.landmark.domain.entities.LakeAreaEntity;
import com.steadings.features.landmark.game.structures.LandmarkStructure;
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
 * Keeps Minecraft's lakes off landmarks. It asks where Minecraft has decided structures start,
 * which does not depend on the order chunks are made in.
 */
public final class LakeHandler {
    /** No instances: only static members. */
    private LakeHandler() {}

    /** Whether a lake asked for at this place would reach a landmark. */
    public static boolean reachesLandmark(WorldGenLevel level, BlockPos origin) {
        LakeAreaEntity lake = new LakeAreaEntity(origin.getX(), origin.getY(), origin.getZ());
        return (level instanceof WorldGenRegion region ? around(region) : covered(level, lake))
                .anyMatch(start -> reaches(lake, start));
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
     * Outside world generation, the landmarks recorded for the chunks the lake covers, so that no
     * further chunk is loaded just to be asked.
     */
    private static Stream<StructureStart> covered(WorldGenLevel level, LakeAreaEntity lake) {
        StructureManager structures = level.getLevel().structureManager();
        return ChunkPos.rangeClosed(
                        new ChunkPos(lake.minX() >> 4, lake.minZ() >> 4),
                        new ChunkPos(lake.maxX() >> 4, lake.maxZ() >> 4))
                .flatMap(chunk ->
                        structures
                                .startsForStructure(
                                        chunk, structure -> structure instanceof LandmarkStructure)
                                .stream());
    }

    /** Whether a lake would reach a landmark that keeps lakes off. */
    private static boolean reaches(LakeAreaEntity lake, StructureStart start) {
        int margin = ((LandmarkStructure) start.getStructure()).lakeMargin();
        return margin >= 0
                && start.getPieces().stream()
                        .map(StructurePiece::getBoundingBox)
                        .anyMatch(box ->
                                lake.reaches(
                                        box.minX(),
                                        box.minY(),
                                        box.minZ(),
                                        box.maxX(),
                                        box.maxY(),
                                        box.maxZ(),
                                        margin));
    }
}
