package com.steadings.landmark;

import com.steadings.resident.Resident;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * One landmark as a pack creator defined it in landmarks/&lt;id&gt;.json. Already validated: every value is one Minecraft accepts.
 *
 * @param biomes biome ids, or tags starting with '#'
 */
public record Landmark(String id, boolean enabled, String template, List<String> biomes, int spacing, int separation, int salt,
                       float frequency, TerrainAdaptation terrainAdaptation, SurfaceHeightmap heightmap, int yOffset,
                       Map<String, Resident> residents, Optional<ExclusionZone> exclusionZone) {
    public Landmark {
        biomes = List.copyOf(biomes);
        residents = Map.copyOf(residents);
    }

    Landmark withoutExclusionZone() {
        return new Landmark(id, enabled, template, biomes, spacing, separation, salt, frequency, terrainAdaptation, heightmap, yOffset,
                residents, Optional.empty());
    }
}
