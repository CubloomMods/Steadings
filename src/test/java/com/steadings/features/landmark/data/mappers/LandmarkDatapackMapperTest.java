package com.steadings.features.landmark.data.mappers;

import static com.steadings.core.constants.Constants.Landmark.ANY_TERRAIN;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.Protection;
import com.steadings.core.constants.Enums.SurfaceHeightmap;
import com.steadings.core.constants.Enums.TerrainAdaptation;
import com.steadings.features.anchor.data.parsers.AnchorSettingsParser;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.landmark.data.parsers.LandmarkParser;
import com.steadings.features.landmark.domain.entities.BuildingEntity;
import com.steadings.features.landmark.domain.entities.ExclusionZoneEntity;
import com.steadings.features.landmark.domain.entities.LandmarkEntity;
import com.steadings.features.landmark.domain.entities.LandmarkSnapshotEntity;
import com.steadings.features.landmark.domain.entities.LoadedLandmarkEntity;
import com.steadings.features.landmark.domain.entities.PositionsEntity;
import com.steadings.features.landmark.domain.entities.VariantEntity;
import com.steadings.features.resident.domain.entities.MannerEntity;
import com.steadings.features.resident.domain.entities.ResidentEntity;
import com.steadings.features.resident.domain.entities.ResidentPolicyEntity;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class LandmarkDatapackMapperTest {
    private static Map<String, byte[]> files(
            SurfaceHeightmap heightmap, Map<String, ResidentEntity> residents) {
        LandmarkEntity landmark =
                new LandmarkEntity(
                        "hut",
                        true,
                        List.of(
                                new VariantEntity("old/ruin.nbt", 1, PositionsEntity.NONE),
                                new VariantEntity("any.nbt", 3, PositionsEntity.NONE)),
                        List.of("minecraft:plains", "#minecraft:is_forest"),
                        20,
                        4,
                        7,
                        0.5F,
                        TerrainAdaptation.NONE,
                        heightmap,
                        3,
                        6,
                        false,
                        5,
                        residents,
                        Map.of(),
                        Optional.empty(),
                        com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE,
                        AnchorSettingsEntity.NONE,
                        BuildingEntity.DEFAULT);
        return LandmarkDatapackMapper.files(
                "steadings",
                new LandmarkSnapshotEntity(
                        List.of(
                                new LoadedLandmarkEntity(
                                        landmark,
                                        Map.of(
                                                "any.nbt",
                                                new byte[] {1, 2},
                                                "old/ruin.nbt",
                                                new byte[] {3}),
                                        Map.of())),
                        Map.of(),
                        List.of()));
    }

    private static JsonObject json(Map<String, byte[]> files, String path) {
        return JsonParser.parseString(new String(files.get(path), StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    @Nested
    @DisplayName("Method files() behaves correctly")
    class FilesMethod {
        @Test
        void filesWritesOnlyTheMannerThatDiffersFromTheUsual() {
            var structure =
                    structureOf(
                            "\"residents\": {\"guard\": {\"entity\": \"a:b\", \"facing\": \"west\", \"flee\":"
                                    + " {\"away\": 30}}}");

            var guard = structure.getAsJsonObject("residents").getAsJsonObject("guard");
            assertEquals("west", guard.get("facing").getAsString());
            assertEquals(30, guard.get("fleeAway").getAsInt());
            assertFalse(guard.has("homeSpeed"));
            assertFalse(guard.has("chaseRange"));
            assertFalse(guard.has("fleeNear"));
            assertFalse(guard.has("fleeSpeed"));
        }

        @Test
        void filesWritesAFixedRotationAsTurnsAndNothingForARandomOne() {
            for (var written :
                    Map.of("\"north\"", 0, "\"east\"", 1, "\"south\"", 2, "\"west\"", 3)
                            .entrySet()) {
                assertEquals(
                        written.getValue(),
                        structureOf("\"rotation\": " + written.getKey())
                                .get("quarter_turns")
                                .getAsInt());
            }
            assertFalse(structureOf("\"rotation\": \"random\"").has("quarter_turns"));
        }

        @Test
        void filesWritesTheStepAndTheLakeMargin() {
            var structure = structureOf("\"step\": \"top_layer_modification\", \"lakeMargin\": 0");

            assertEquals("top_layer_modification", structure.get("step").getAsString());
            assertEquals(0, structure.get("lake_margin").getAsInt());
        }

        private JsonObject structureOf(String fields) {
            var landmark =
                    new LandmarkParser(snbt -> Set.of())
                            .parse(
                                    "hut",
                                    JsonParser.parseString(
                                                    "{\"template\": \"a.nbt\", \"biomes\": [\"minecraft:plains\"], "
                                                            + fields
                                                            + "}")
                                            .getAsJsonObject())
                            .landmark()
                            .orElseThrow();
            return json(
                    LandmarkDatapackMapper.files(
                            "steadings",
                            new LandmarkSnapshotEntity(
                                    List.of(new LoadedLandmarkEntity(landmark, Map.of(), Map.of())),
                                    Map.of(),
                                    List.of())),
                    "worldgen/structure/hut.json");
        }

        @Test
        void filesWritesAnInstalledTemplatesIdUnchangedAndShipsNoFileForIt() {
            var parsed =
                    new LandmarkParser(snbt -> Set.of())
                            .parse(
                                    "hut",
                                    JsonParser.parseString(
                                                    "{\"template\": \"mod:houses/tall\", \"biomes\": [\"minecraft:plains\"]}")
                                            .getAsJsonObject())
                            .landmark()
                            .orElseThrow();
            var files =
                    LandmarkDatapackMapper.files(
                            "steadings",
                            new LandmarkSnapshotEntity(
                                    List.of(new LoadedLandmarkEntity(parsed, Map.of(), Map.of())),
                                    Map.of(),
                                    List.of()));

            assertEquals(
                    "[{\"template\":\"mod:houses/tall\",\"weight\":1}]",
                    json(files, "worldgen/structure/hut.json")
                            .getAsJsonArray("variants")
                            .toString());
            assertTrue(files.keySet().stream().noneMatch(path -> path.startsWith("structure/")));
        }

        @Test
        void filesWritesAVariantsPositionsAndNoneForAnEmptyBuilding() {
            var parsed =
                    new LandmarkParser(snbt -> Set.of())
                            .parse(
                                    "hut",
                                    JsonParser.parseString(
                                                    "{\"biomes\": [\"minecraft:plains\"], \"residents\": {\"guard\":"
                                                            + " {\"entity\": \"a:b\"}}, \"loot\": {\"box\": {\"table\": \"x:y\"}}, \"variants\": [{\"template\": \"a.nbt\","
                                                            + " \"at\": {\"residents\": {\"guard\": [[1, 2, 3], [4, 5, 6]]}, \"loot\": {\"box\": [[7, 8, 9]]}, \"anchor\": [1, 1, 1]}},"
                                                            + " {\"template\": \"b.nbt\"}]}")
                                            .getAsJsonObject())
                            .landmark()
                            .orElseThrow();
            var files =
                    LandmarkDatapackMapper.files(
                            "steadings",
                            new LandmarkSnapshotEntity(
                                    List.of(new LoadedLandmarkEntity(parsed, Map.of(), Map.of())),
                                    Map.of(),
                                    List.of()));

            assertEquals(
                    "[{\"template\":\"steadings:hut/a\",\"weight\":1,\"residents\":{\"guard\":[[1,2,3],[4,5,6]]},\"loot\":{\"box\":[[7,8,9]]},\"anchor\":[1,1,1]},"
                            + "{\"template\":\"steadings:hut/b\",\"weight\":1}]",
                    json(files, "worldgen/structure/hut.json")
                            .getAsJsonArray("variants")
                            .toString());
        }

        @Test
        void filesTurnsALandmarkIntoADatapack() {
            Map<String, byte[]> files = files(SurfaceHeightmap.WORLD_SURFACE_WG, Map.of());

            assertEquals(
                    Set.of(
                            "structure/hut/any.nbt",
                            "structure/hut/old/ruin.nbt",
                            "tags/worldgen/biome/landmark/hut.json",
                            "worldgen/structure/hut.json",
                            "worldgen/structure_set/hut.json"),
                    files.keySet());
            assertArrayEquals(new byte[] {1, 2}, files.get("structure/hut/any.nbt"));
            assertArrayEquals(new byte[] {3}, files.get("structure/hut/old/ruin.nbt"));
            JsonObject structure = json(files, "worldgen/structure/hut.json");
            assertEquals("#steadings:landmark/hut", structure.get("biomes").getAsString());
            assertEquals("none", structure.get("terrain_adaptation").getAsString());
            assertEquals("steadings:landmark", structure.get("type").getAsString());
            assertEquals(
                    "[{\"template\":\"steadings:hut/any\",\"weight\":3},{\"template\":\"steadings:hut/old/ruin\",\"weight\":1}]",
                    structure.getAsJsonArray("variants").toString());
            assertEquals("WORLD_SURFACE_WG", structure.get("heightmap").getAsString());
            assertEquals(3, structure.get("y_offset").getAsInt());
            assertEquals(6, structure.get("max_height_difference").getAsInt());
            assertFalse(structure.get("allow_water").getAsBoolean());
            assertEquals(5, structure.get("min_distance").getAsInt());
            JsonObject placement =
                    json(files, "worldgen/structure_set/hut.json").getAsJsonObject("placement");
            assertEquals(20, placement.get("spacing").getAsInt());
            assertEquals(4, placement.get("separation").getAsInt());
            assertEquals(7, placement.get("salt").getAsInt());
            assertEquals(0.5F, placement.get("frequency").getAsFloat());
        }

        @Test
        void filesMakesEveryBiomeEntryOptional() {
            var values =
                    json(
                                    files(SurfaceHeightmap.NONE, Map.of()),
                                    "tags/worldgen/biome/landmark/hut.json")
                            .getAsJsonArray("values");

            assertEquals(2, values.size());
            values.forEach(
                    value -> assertFalse(value.getAsJsonObject().get("required").getAsBoolean()));
        }

        @Test
        void filesMakesTheHeightAbsoluteWithoutAHeightmap() {
            assertFalse(
                    json(files(SurfaceHeightmap.NONE, Map.of()), "worldgen/structure/hut.json")
                            .has("heightmap"));
        }

        @Test
        void filesPutsTheResidentsWithTheStructure() {
            var files =
                    files(
                            SurfaceHeightmap.NONE,
                            Map.of(
                                    "a",
                                    new ResidentEntity(
                                            "m:n",
                                            Optional.of("{Age:1}"),
                                            Optional.of(30),
                                            new ResidentPolicyEntity(
                                                    CombatMode.PASSIVE,
                                                    Optional.of(8),
                                                    Set.of(
                                                            Protection.ENVIRONMENT,
                                                            Protection.PLAYERS),
                                                    false,
                                                    MannerEntity.USUAL)),
                                    "b",
                                    new ResidentEntity(
                                            "m:o",
                                            Optional.empty(),
                                            Optional.empty(),
                                            ResidentPolicyEntity.NATIVE)));

            JsonObject element = json(files, "worldgen/structure/hut.json");
            assertEquals(
                    "{Age:1}",
                    element.getAsJsonObject("residents")
                            .getAsJsonObject("a")
                            .get("nbt")
                            .getAsString());
            assertFalse(element.getAsJsonObject("residents").getAsJsonObject("b").has("nbt"));
            assertEquals(
                    30,
                    element.getAsJsonObject("residents")
                            .getAsJsonObject("a")
                            .get("respawnSeconds")
                            .getAsInt());
            assertFalse(
                    element.getAsJsonObject("residents")
                            .getAsJsonObject("b")
                            .has("respawnSeconds"));
            JsonObject written = element.getAsJsonObject("residents").getAsJsonObject("a");
            assertEquals("passive", written.get("combat").getAsString());
            assertEquals(8, written.get("homeRadius").getAsInt());
            assertEquals(
                    "[\"players\",\"environment\"]",
                    written.getAsJsonArray("protectFrom").toString());
            assertFalse(written.get("dropLoot").getAsBoolean());
            // A native resident carries no policy field at all.
            assertEquals(
                    Set.of("entity"),
                    element.getAsJsonObject("residents").getAsJsonObject("b").keySet());
        }

        @Test
        void filesGivesEveryLandmarkItsOwnFiles() {
            LandmarkEntity first =
                    new LandmarkEntity(
                            "a",
                            true,
                            List.of(new VariantEntity("any.nbt", 1, PositionsEntity.NONE)),
                            List.of("minecraft:plains"),
                            20,
                            4,
                            1,
                            1.0F,
                            TerrainAdaptation.BEARD_BOX,
                            SurfaceHeightmap.OCEAN_FLOOR_WG,
                            0,
                            10,
                            true,
                            4,
                            Map.of(),
                            Map.of(),
                            Optional.empty(),
                            com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE,
                            AnchorSettingsEntity.NONE,
                            BuildingEntity.DEFAULT);
            LandmarkEntity second =
                    new LandmarkEntity(
                            "b",
                            true,
                            List.of(new VariantEntity("any.nbt", 1, PositionsEntity.NONE)),
                            List.of("minecraft:desert"),
                            30,
                            4,
                            2,
                            1.0F,
                            TerrainAdaptation.BURY,
                            SurfaceHeightmap.NONE,
                            0,
                            ANY_TERRAIN,
                            true,
                            0,
                            Map.of(),
                            Map.of(),
                            Optional.of(new ExclusionZoneEntity("minecraft:villages", 6)),
                            com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE,
                            AnchorSettingsEntity.NONE,
                            BuildingEntity.DEFAULT);

            var files =
                    LandmarkDatapackMapper.files(
                            "steadings",
                            new LandmarkSnapshotEntity(
                                    List.of(
                                            new LoadedLandmarkEntity(
                                                    first,
                                                    Map.of("any.nbt", new byte[] {1}),
                                                    Map.of()),
                                            new LoadedLandmarkEntity(
                                                    second,
                                                    Map.of("any.nbt", new byte[] {2}),
                                                    Map.of())),
                                    Map.of(),
                                    List.of()));

            assertEquals(8, files.size());
            assertEquals(
                    "beard_box",
                    json(files, "worldgen/structure/a.json")
                            .get("terrain_adaptation")
                            .getAsString());
            assertEquals(
                    "bury",
                    json(files, "worldgen/structure/b.json")
                            .get("terrain_adaptation")
                            .getAsString());
            assertArrayEquals(new byte[] {2}, files.get("structure/b/any.nbt"));
            assertFalse(
                    json(files, "worldgen/structure_set/a.json")
                            .getAsJsonObject("placement")
                            .has("exclusion_zone"));
            JsonObject zone =
                    json(files, "worldgen/structure_set/b.json")
                            .getAsJsonObject("placement")
                            .getAsJsonObject("exclusion_zone");
            assertEquals("minecraft:villages", zone.get("other_set").getAsString());
            assertEquals(6, zone.get("chunk_count").getAsInt());
        }

        @Test
        void filesAddsTheLootMappingOnlyWhenThereIsOne() {
            LandmarkEntity landmark =
                    new LandmarkEntity(
                            "a",
                            true,
                            List.of(new VariantEntity("any.nbt", 1, PositionsEntity.NONE)),
                            List.of("minecraft:plains"),
                            20,
                            4,
                            1,
                            1.0F,
                            TerrainAdaptation.NONE,
                            SurfaceHeightmap.NONE,
                            0,
                            ANY_TERRAIN,
                            true,
                            0,
                            Map.of(),
                            Map.of(
                                    "treasure",
                                    "minecraft:chests/simple_dungeon",
                                    "supplies",
                                    "steadings:camp/supplies"),
                            Optional.empty(),
                            com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE,
                            AnchorSettingsEntity.NONE,
                            BuildingEntity.DEFAULT);

            var files =
                    LandmarkDatapackMapper.files(
                            "steadings",
                            new LandmarkSnapshotEntity(
                                    List.of(
                                            new LoadedLandmarkEntity(
                                                    landmark,
                                                    Map.of("any.nbt", new byte[] {1}),
                                                    Map.of())),
                                    Map.of(),
                                    List.of()));

            assertEquals(
                    "{\"supplies\":\"steadings:camp/supplies\",\"treasure\":\"minecraft:chests/simple_dungeon\"}",
                    json(files, "worldgen/structure/a.json").getAsJsonObject("loot").toString());
            assertFalse(
                    json(files(SurfaceHeightmap.NONE, Map.of()), "worldgen/structure/hut.json")
                            .has("loot"));
        }

        @Test
        void filesPutsLootTablesWhereMinecraftLooksEvenWithoutALandmark() {
            var files =
                    LandmarkDatapackMapper.files(
                            "steadings",
                            new LandmarkSnapshotEntity(
                                    List.of(), Map.of("camp/supplies", new byte[] {7}), List.of()));

            assertEquals(Set.of("loot_table/camp/supplies.json"), files.keySet());
            assertArrayEquals(new byte[] {7}, files.get("loot_table/camp/supplies.json"));
        }

        @Test
        void filesMakesNothingWithoutLandmarks() {
            assertEquals(
                    Map.of(),
                    LandmarkDatapackMapper.files(
                            "steadings",
                            new LandmarkSnapshotEntity(List.of(), Map.of(), List.of())));
        }

        @Test
        void filesAddsReactionsOnlyWhenThereAreSome() {
            assertFalse(
                    json(files(SurfaceHeightmap.NONE, Map.of()), "worldgen/structure/hut.json")
                            .has("reactions"));

            var reactions =
                    new com.steadings.features.reaction.data.parsers.ReactionParser(
                                    slot -> true, snbt -> Set.of(), new java.util.ArrayList<>())
                            .parse(
                                    JsonParser.parseString(
                                            "{\"destroyed\": [{\"then\": [{\"do\": \"favor\", \"amount\": 1}]}]}"));
            LandmarkEntity landmark =
                    new LandmarkEntity(
                            "hut",
                            true,
                            List.of(new VariantEntity("any.nbt", 1, PositionsEntity.NONE)),
                            List.of("minecraft:plains"),
                            20,
                            4,
                            7,
                            1.0F,
                            TerrainAdaptation.NONE,
                            SurfaceHeightmap.NONE,
                            0,
                            -1,
                            true,
                            0,
                            Map.of(),
                            Map.of(),
                            Optional.empty(),
                            reactions,
                            AnchorSettingsEntity.NONE,
                            BuildingEntity.DEFAULT);
            var files =
                    LandmarkDatapackMapper.files(
                            "steadings",
                            new LandmarkSnapshotEntity(
                                    List.of(
                                            new LoadedLandmarkEntity(
                                                    landmark,
                                                    Map.of("any.nbt", new byte[] {1}),
                                                    Map.of())),
                                    Map.of(),
                                    List.of()));

            assertEquals(
                    reactions.source(),
                    json(files, "worldgen/structure/hut.json").get("reactions").getAsString());
        }

        @Test
        void filesAddsAnchorSettingsOnlyWhenThereAreSome() {
            assertFalse(
                    json(files(SurfaceHeightmap.NONE, Map.of()), "worldgen/structure/hut.json")
                            .has("anchor"));

            AnchorSettingsEntity anchor =
                    AnchorSettingsParser.parse(
                            JsonParser.parseString(
                                    "{\"block\": \"minecraft:stone\", \"light\": 4}"),
                            problem -> {});
            LandmarkEntity landmark =
                    new LandmarkEntity(
                            "hut",
                            true,
                            List.of(new VariantEntity("any.nbt", 1, PositionsEntity.NONE)),
                            List.of("minecraft:plains"),
                            20,
                            4,
                            7,
                            1.0F,
                            TerrainAdaptation.NONE,
                            SurfaceHeightmap.NONE,
                            0,
                            -1,
                            true,
                            0,
                            Map.of(),
                            Map.of(),
                            Optional.empty(),
                            com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE,
                            anchor,
                            BuildingEntity.DEFAULT);
            var files =
                    LandmarkDatapackMapper.files(
                            "steadings",
                            new LandmarkSnapshotEntity(
                                    List.of(
                                            new LoadedLandmarkEntity(
                                                    landmark,
                                                    Map.of("any.nbt", new byte[] {1}),
                                                    Map.of())),
                                    Map.of(),
                                    List.of()));

            assertEquals(
                    "{\"block\":\"minecraft:stone\",\"light\":4}",
                    json(files, "worldgen/structure/hut.json").get("anchor").getAsString());
        }
    }
}
