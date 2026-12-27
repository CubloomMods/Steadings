package com.steadings.features.landmark.domain.entities;

import com.steadings.core.constants.Enums.SurfaceHeightmap;
import com.steadings.core.constants.Enums.TerrainAdaptation;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.reaction.domain.entities.ReactionsEntity;
import com.steadings.features.resident.domain.entities.ResidentEntity;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * One landmark as a pack creator defined it in landmarks/&lt;id&gt;.json. Already validated: every
 * value is one Minecraft accepts.
 */
public record LandmarkEntity(
        String id,
        boolean enabled,
        /** The buildings it can generate as, at least one, each template once. */
        List<VariantEntity> variants,
        /** Biome ids, or tags starting with '#'. */
        List<String> biomes,
        int spacing,
        int separation,
        int salt,
        float frequency,
        TerrainAdaptation terrainAdaptation,
        SurfaceHeightmap heightmap,
        int yOffset,
        /** How uneven, in blocks, the ground may be; {@link #ANY_TERRAIN} skips the check. */
        int maxHeightDifference,
        /**
         * Whether it may stand on liquid; only false with {@link
         * SurfaceHeightmap#WORLD_SURFACE_WG}.
         */
        boolean allowWater,
        /** The least chunks to the start of a different Steadings landmark. */
        int minDistance,
        Map<String, ResidentEntity> residents,
        /** Loot table ids by the name of the containers that get them. */
        Map<String, String> loot,
        Optional<ExclusionZoneEntity> exclusionZone,
        /** What it does about what happens to it. */
        ReactionsEntity reactions,
        /** How its anchor looks and behaves. */
        AnchorSettingsEntity anchor,
        /** How its building is put into the world. */
        BuildingEntity building) {

    public LandmarkEntity {
        variants = List.copyOf(variants);
        biomes = List.copyOf(biomes);
        residents = Map.copyOf(residents);
        loot = Map.copyOf(loot);
    }

    /** This landmark without its exclusion zone. */
    public LandmarkEntity withoutExclusionZone() {
        return new LandmarkEntity(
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
    public LandmarkEntity withAnchor(AnchorSettingsEntity changed) {
        return new LandmarkEntity(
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
