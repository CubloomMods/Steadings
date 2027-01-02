package com.steadings.features.landmark.domain.entities;

import com.steadings.core.constants.Enums.TerrainShaping;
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
        /** The least chunks between two copies of it. */
        int spacing,
        PlaceOnEntity placeOn,
        TerrainShaping terrain,
        int yOffset,
        Map<String, ResidentEntity> residents,
        /** Loot table ids by the name of the containers that get them. */
        Map<String, String> loot,
        /** What it does about what happens to it. */
        ReactionsEntity reactions,
        /** How its anchor looks and behaves. */
        AnchorSettingsEntity anchor,
        /** How its building is put into the world. */
        BuildingEntity building,
        /** Blocks around the building in which, as inside it, no monster spawns naturally. */
        Optional<Integer> noMonsterSpawns) {

    public LandmarkEntity {
        variants = List.copyOf(variants);
        biomes = List.copyOf(biomes);
        residents = Map.copyOf(residents);
        loot = Map.copyOf(loot);
    }

    /** This landmark with other foundation blocks. */
    public LandmarkEntity withFoundationBlocks(List<String> blocks) {
        return new LandmarkEntity(
                id,
                enabled,
                variants,
                biomes,
                spacing,
                placeOn,
                terrain,
                yOffset,
                residents,
                loot,
                reactions,
                anchor,
                new BuildingEntity(
                        building.rotation(),
                        building.step(),
                        building.clear(),
                        building.keepOut(),
                        building.foundation().withBlocks(blocks)),
                noMonsterSpawns);
    }

    /** This landmark with other anchor settings. */
    public LandmarkEntity withAnchor(AnchorSettingsEntity changed) {
        return new LandmarkEntity(
                id,
                enabled,
                variants,
                biomes,
                spacing,
                placeOn,
                terrain,
                yOffset,
                residents,
                loot,
                reactions,
                changed,
                building,
                noMonsterSpawns);
    }
}
