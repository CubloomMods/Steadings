package com.steadings.features.landmark.generation.game.handlers;

import static com.steadings.core.constants.Constants.Generation.MAX_LAKE_MARGIN;

import com.steadings.features.landmark.generation.domain.entities.LakeAreaEntity;
import com.steadings.features.landmark.generation.game.structures.LandmarkStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Keeps Minecraft's lakes off landmarks. It asks for the structures Minecraft has already recorded
 * for the chunks around the lake, so the answer does not depend on the order chunks are made in.
 */
public final class LakeHandler {
    /** No instances: only static members. */
    private LakeHandler() {}

    /** Whether a lake asked for at this place would reach a landmark. */
    public static boolean reachesLandmark(WorldGenLevel level, BlockPos origin) {
        LakeAreaEntity lake = new LakeAreaEntity(origin.getX(), origin.getY(), origin.getZ());
        StructureManager structures = level.getLevel().structureManager();
        ChunkPos centre = new ChunkPos(origin);
        // Outside world generation a further chunk would be loaded just to be asked.
        int margin = 0;
        if (level instanceof WorldGenRegion region) {
            structures = structures.forWorldGenRegion(region);
            centre = region.getCenter();
            margin = MAX_LAKE_MARGIN;
        }
        // A landmark's margin is not known before it is found, so the widest one is searched.
        int lastX = LakeAreaEntity.searchedChunk(lake.maxX() + margin, centre.x);
        int lastZ = LakeAreaEntity.searchedChunk(lake.maxZ() + margin, centre.z);
        for (int x = LakeAreaEntity.searchedChunk(lake.minX() - margin, centre.x);
                x <= lastX;
                x++) {
            for (int z = LakeAreaEntity.searchedChunk(lake.minZ() - margin, centre.z);
                    z <= lastZ;
                    z++) {
                if (structures
                        .startsForStructure(
                                new ChunkPos(x, z),
                                structure -> structure instanceof LandmarkStructure)
                        .stream()
                        .anyMatch(start -> reaches(lake, start))) {
                    return true;
                }
            }
        }
        return false;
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
