package com.steadings.landmark;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.steadings.resident.CombatMode;
import com.steadings.resident.Protection;
import com.steadings.resident.Resident;
import com.steadings.resident.ResidentPolicy;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class LandmarkDatapackTest {
    private static Map<String, byte[]> files(SurfaceHeightmap heightmap, Map<String, Resident> residents) {
        Landmark landmark = new Landmark("hut", true, "any.nbt", List.of("minecraft:plains", "#minecraft:is_forest"), 20, 4, 7, 0.5F,
                TerrainAdaptation.NONE, heightmap, 3, residents, Optional.empty());
        return LandmarkDatapack.files("steadings",
                new LandmarkSnapshot(List.of(new LoadedLandmark(landmark, new byte[] {1, 2})), List.of()));
    }

    private static JsonObject json(Map<String, byte[]> files, String path) {
        return JsonParser.parseString(new String(files.get(path), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void aLandmarkBecomesTheFilesOfADatapack() {
        Map<String, byte[]> files = files(SurfaceHeightmap.WORLD_SURFACE_WG, Map.of());

        assertEquals(Set.of("structure/hut.nbt", "tags/worldgen/biome/landmark/hut.json", "worldgen/template_pool/hut/start.json",
                "worldgen/structure/hut.json", "worldgen/structure_set/hut.json"), files.keySet());
        assertArrayEquals(new byte[] {1, 2}, files.get("structure/hut.nbt"));
        JsonObject structure = json(files, "worldgen/structure/hut.json");
        assertEquals("#steadings:landmark/hut", structure.get("biomes").getAsString());
        assertEquals("none", structure.get("terrain_adaptation").getAsString());
        assertEquals("WORLD_SURFACE_WG", structure.get("project_start_to_heightmap").getAsString());
        assertEquals(3, structure.getAsJsonObject("start_height").get("absolute").getAsInt());
        JsonObject placement = json(files, "worldgen/structure_set/hut.json").getAsJsonObject("placement");
        assertEquals(20, placement.get("spacing").getAsInt());
        assertEquals(4, placement.get("separation").getAsInt());
        assertEquals(7, placement.get("salt").getAsInt());
        assertEquals(0.5F, placement.get("frequency").getAsFloat());
    }

    @Test
    void everyBiomeEntryIsOptional() {
        var values = json(files(SurfaceHeightmap.NONE, Map.of()), "tags/worldgen/biome/landmark/hut.json").getAsJsonArray("values");

        assertEquals(2, values.size());
        values.forEach(value -> assertFalse(value.getAsJsonObject().get("required").getAsBoolean()));
    }

    @Test
    void withoutAHeightmapTheHeightIsAbsolute() {
        assertFalse(json(files(SurfaceHeightmap.NONE, Map.of()), "worldgen/structure/hut.json").has("project_start_to_heightmap"));
    }

    @Test
    void theResidentsTravelWithThePoolElement() {
        var files = files(SurfaceHeightmap.NONE, Map.of("a", new Resident("m:n", Optional.of("{Age:1}"), Optional.of(30), new ResidentPolicy(CombatMode.PASSIVE, Optional.of(8),
                        Set.of(Protection.ENVIRONMENT, Protection.PLAYERS), false)),
                "b", new Resident("m:o", Optional.empty(), Optional.empty(), ResidentPolicy.NATIVE)));

        JsonObject element = json(files, "worldgen/template_pool/hut/start.json").getAsJsonArray("elements").get(0)
                .getAsJsonObject().getAsJsonObject("element");
        assertEquals("steadings:hut", element.get("location").getAsString());
        assertEquals("{Age:1}", element.getAsJsonObject("residents").getAsJsonObject("a").get("nbt").getAsString());
        assertFalse(element.getAsJsonObject("residents").getAsJsonObject("b").has("nbt"));
        assertEquals(30, element.getAsJsonObject("residents").getAsJsonObject("a").get("respawnSeconds").getAsInt());
        assertFalse(element.getAsJsonObject("residents").getAsJsonObject("b").has("respawnSeconds"));
        JsonObject written = element.getAsJsonObject("residents").getAsJsonObject("a");
        assertEquals("passive", written.get("combat").getAsString());
        assertEquals(8, written.get("homeRadius").getAsInt());
        assertEquals("[\"players\",\"environment\"]", written.getAsJsonArray("protectFrom").toString());
        assertFalse(written.get("dropLoot").getAsBoolean());
        // A native resident carries no policy field at all.
        assertEquals(Set.of("entity"), element.getAsJsonObject("residents").getAsJsonObject("b").keySet());
    }

    @Test
    void everyLandmarkGetsItsOwnFiles() {
        Landmark first = new Landmark("a", true, "any.nbt", List.of("minecraft:plains"), 20, 4, 1, 1.0F,
                TerrainAdaptation.BEARD_BOX, SurfaceHeightmap.OCEAN_FLOOR_WG, 0, Map.of(), Optional.empty());
        Landmark second = new Landmark("b", true, "any.nbt", List.of("minecraft:desert"), 30, 4, 2, 1.0F,
                TerrainAdaptation.BURY, SurfaceHeightmap.NONE, 0, Map.of(),
                Optional.of(new ExclusionZone("minecraft:villages", 6)));

        var files = LandmarkDatapack.files("steadings", new LandmarkSnapshot(
                List.of(new LoadedLandmark(first, new byte[] {1}), new LoadedLandmark(second, new byte[] {2})), List.of()));

        assertEquals(10, files.size());
        assertEquals("beard_box", json(files, "worldgen/structure/a.json").get("terrain_adaptation").getAsString());
        assertEquals("bury", json(files, "worldgen/structure/b.json").get("terrain_adaptation").getAsString());
        assertEquals("steadings:b/start", json(files, "worldgen/structure/b.json").get("start_pool").getAsString());
        assertArrayEquals(new byte[] {2}, files.get("structure/b.nbt"));
        assertFalse(json(files, "worldgen/structure_set/a.json").getAsJsonObject("placement").has("exclusion_zone"));
        JsonObject zone = json(files, "worldgen/structure_set/b.json").getAsJsonObject("placement").getAsJsonObject("exclusion_zone");
        assertEquals("minecraft:villages", zone.get("other_set").getAsString());
        assertEquals(6, zone.get("chunk_count").getAsInt());
    }
}
