package com.steadings.features.tools.game.services;

import static com.steadings.core.constants.Constants.Locate.LOCATE_RINGS;

import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.tools.domain.calculators.SearchRadiusCalculator;
import com.steadings.features.tools.domain.states.LocateSearchState;
import com.steadings.features.tools.game.dtos.LocateSearchDto;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** Prepares a search for a landmark that has not been destroyed, asking what /locate asks. */
public final class LocateSearchService {
    /** No instances: only static members. */
    private LocateSearchService() {}

    /**
     * A search from a place, looking at nothing until it is advanced. With a radius in blocks it
     * passes over what lies further; it never goes past the rings of /locate.
     */
    public static LocateSearchDto search(
            CommandSourceStack source,
            ResourceLocation id,
            Holder<Structure> landmark,
            BlockPos from,
            OptionalInt radius) {
        ServerLevel level = source.getLevel();
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        List<RandomSpreadStructurePlacement> placements =
                state.getPlacementsForStructure(landmark).stream()
                        .filter(RandomSpreadStructurePlacement.class::isInstance)
                        .map(RandomSpreadStructurePlacement.class::cast)
                        .toList();
        int rings =
                radius.isEmpty()
                        ? LOCATE_RINGS
                        : placements.stream()
                                .mapToInt(placement ->
                                        SearchRadiusCalculator.rings(
                                                radius.getAsInt(),
                                                placement.spacing(),
                                                LOCATE_RINGS))
                                .max()
                                .orElse(0);
        int chunkX = SectionPos.blockToSectionCoord(from.getX());
        int chunkZ = SectionPos.blockToSectionCoord(from.getZ());
        LocateSearchState<RandomSpreadStructurePlacement, BlockPos> search =
                new LocateSearchState<>(
                        rings,
                        placements,
                        (placement, cellX, cellZ) -> {
                            ChunkPos chunk =
                                    placement.getPotentialStructureChunk(
                                            state.getLevelSeed(),
                                            chunkX + placement.spacing() * cellX,
                                            chunkZ + placement.spacing() * cellZ);
                            BlockPos place = placement.getLocatePos(chunk);
                            if (radius.isPresent()
                                    && !SearchRadiusCalculator.within(
                                            radius.getAsInt(),
                                            from.getX(),
                                            from.getZ(),
                                            place.getX(),
                                            place.getZ())) return Optional.empty();
                            // Asked first: a destroyed place is known, so there is nothing to look
                            // up for it.
                            if (SavedLandmarkRepository.of(level)
                                    .index()
                                    .get(id.toString(), chunk.toLong())
                                    .filter(LandmarkRecordEntity::destroyed)
                                    .isPresent()) return Optional.empty();
                            return generates(level, landmark.value(), placement, chunk)
                                    ? Optional.of(place)
                                    : Optional.empty();
                        },
                        found -> (long) from.distSqr(found));
        return new LocateSearchDto(source, id, level, from, search);
    }

    /**
     * Whether the structure has a start in a chunk, finding out as /locate does: no chunk is
     * generated further than its starts.
     */
    private static boolean generates(
            ServerLevel level,
            Structure structure,
            RandomSpreadStructurePlacement placement,
            ChunkPos chunk) {
        StructureCheckResult presence =
                level.structureManager().checkStructurePresence(chunk, structure, placement, false);
        if (presence != StructureCheckResult.CHUNK_LOAD_NEEDED)
            return presence == StructureCheckResult.START_PRESENT;
        ChunkAccess access = level.getChunk(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS);
        StructureStart start =
                level.structureManager()
                        .getStartForStructure(SectionPos.bottomOf(access), structure, access);
        return start != null && start.isValid();
    }
}
