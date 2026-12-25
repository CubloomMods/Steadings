package com.steadings.features.lake;

import com.steadings.features.generation.LandmarkStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Keeps Minecraft's lakes off landmarks. It asks for the structures Minecraft has already recorded
 * for the chunks the lake covers, so the answer does not depend on the order chunks are made in.
 */
public final class LakeGuard {
    private LakeGuard() {}

    /** Whether a lake asked for at this place would reach a landmark. */
    public static boolean reachesLandmark(WorldGenLevel level, BlockPos origin) {
        LakeArea lake = new LakeArea(origin.getX(), origin.getY(), origin.getZ());
        StructureManager structures = level.getLevel().structureManager();
        if (level instanceof WorldGenRegion region) {
            structures = structures.forWorldGenRegion(region);
        }
        // Only the chunks the lake itself covers: further ones may not be ready to be read.
        for (int x = lake.minX() >> 4; x <= lake.maxX() >> 4; x++) {
            for (int z = lake.minZ() >> 4; z <= lake.maxZ() >> 4; z++) {
                if (structures
                        .startsForStructure(
                                new ChunkPos(x, z),
                                structure -> structure instanceof LandmarkStructure)
                        .stream()
                        .flatMap(start -> start.getPieces().stream())
                        .anyMatch(piece -> reaches(lake, piece.getBoundingBox()))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean reaches(LakeArea lake, BoundingBox box) {
        return lake.reaches(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
    }
}
