package com.steadings.features.landmark.domain;

import com.steadings.core.constants.Enums.SurfaceHeightmap;
import com.steadings.core.constants.Enums.TerrainAdaptation;
import com.steadings.features.anchor.domain.AnchorSettings;
import com.steadings.features.reaction.domain.Reactions;
import com.steadings.features.resident.domain.Resident;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * One landmark as a pack creator defined it in landmarks/&lt;id&gt;.json. Already validated: every
 * value is one Minecraft accepts.
 *
 * @param variants the buildings it can generate as, at least one, each template once
 * @param biomes biome ids, or tags starting with '#'
 * @param maxHeightDifference how uneven, in blocks, the ground under it may be; {@link
 *     #ANY_TERRAIN} skips the check
 * @param allowWater whether it may stand on water or lava; only false with {@link
 *     SurfaceHeightmap#WORLD_SURFACE_WG}, the one heightmap that would put it on top
 * @param minDistance least distance, in chunks, to the start of a different Steadings landmark
 * @param loot loot table ids by the name of the containers that get them
 * @param reactions what it does about what happens to it
 * @param anchor how its anchor looks and behaves
 * @param building how its building is put into the world
 */
public record Landmark(
        String id,
        boolean enabled,
        List<Variant> variants,
        List<String> biomes,
        int spacing,
        int separation,
        int salt,
        float frequency,
        TerrainAdaptation terrainAdaptation,
        SurfaceHeightmap heightmap,
        int yOffset,
        int maxHeightDifference,
        boolean allowWater,
        int minDistance,
        Map<String, Resident> residents,
        Map<String, String> loot,
        Optional<ExclusionZone> exclusionZone,
        Reactions reactions,
        AnchorSettings anchor,
        Building building) {

    /** A landmark whose building is put into the world the usual way. */
    public Landmark(
            String id,
            boolean enabled,
            List<Variant> variants,
            List<String> biomes,
            int spacing,
            int separation,
            int salt,
            float frequency,
            TerrainAdaptation terrainAdaptation,
            SurfaceHeightmap heightmap,
            int yOffset,
            int maxHeightDifference,
            boolean allowWater,
            int minDistance,
            Map<String, Resident> residents,
            Map<String, String> loot,
            Optional<ExclusionZone> exclusionZone,
            Reactions reactions,
            AnchorSettings anchor) {
        this(
                id,
                enabled,
                variants,
                biomes,
                spacing,
                separation,
                salt,
                frequency,
                terrainAdaptation,
                heightmap,
                yOffset,
                maxHeightDifference,
                allowWater,
                minDistance,
                residents,
                loot,
                exclusionZone,
                reactions,
                anchor,
                Building.DEFAULT);
    }

    public Landmark {
        variants = List.copyOf(variants);
        biomes = List.copyOf(biomes);
        residents = Map.copyOf(residents);
        loot = Map.copyOf(loot);
    }

    /** This landmark without its exclusion zone. */
    public Landmark withoutExclusionZone() {
        return new Landmark(
                id,
                enabled,
                variants,
                biomes,
                spacing,
                separation,
                salt,
                frequency,
                terrainAdaptation,
                heightmap,
                yOffset,
                maxHeightDifference,
                allowWater,
                minDistance,
                residents,
                loot,
                Optional.empty(),
                reactions,
                anchor,
                building);
    }

    /** This landmark with other anchor settings. */
    public Landmark withAnchor(AnchorSettings changed) {
        return new Landmark(
                id,
                enabled,
                variants,
                biomes,
                spacing,
                separation,
                salt,
                frequency,
                terrainAdaptation,
                heightmap,
                yOffset,
                maxHeightDifference,
                allowWater,
                minDistance,
                residents,
                loot,
                exclusionZone,
                reactions,
                changed,
                building);
    }
}
