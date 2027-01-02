package com.steadings.features.landmark.data.mappers;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.PlaceOn;
import com.steadings.core.constants.Enums.Protection;
import com.steadings.core.constants.Enums.TerrainShaping;
import com.steadings.features.anchor.data.parsers.AnchorSettingsParser;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.landmark.data.dtos.PackFoldersDto;
import com.steadings.features.landmark.data.parsers.LandmarkParser;
import com.steadings.features.landmark.domain.entities.BuildingEntity;
import com.steadings.features.landmark.domain.entities.LandmarkEntity;
import com.steadings.features.landmark.domain.entities.LandmarkSnapshotEntity;
import com.steadings.features.landmark.domain.entities.LoadedLandmarkEntity;
import com.steadings.features.landmark.domain.entities.PlaceOnEntity;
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
    /** The mapper with 1.21.1's folder names. */
    private static Map<String, byte[]> files(String namespace, LandmarkSnapshotEntity snapshot) {
        return LandmarkDatapackMapper.files(
                namespace, snapshot, new PackFoldersDto("loot_table", "structure"));
    }

    private static Map<String, byte[]> files(
            PlaceOn surface, Map<String, ResidentEntity> residents) {
        LandmarkEntity landmark =
                new LandmarkEntity(
                        "hut",
                        true,
                        List.of(
                                new VariantEntity("old/ruin.nbt", 1, PositionsEntity.NONE),
                                new VariantEntity("any.nbt", 3, PositionsEntity.NONE)),
                        List.of("minecraft:plains", "#minecraft:is_forest"),
                        20,
                        place(surface),
                        TerrainShaping.NONE,
                        3,
                        residents,
                        Map.of(),
                        com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE,
                        AnchorSettingsEntity.NONE,
                        BuildingEntity.DEFAULT,
                        Optional.empty());
        return files(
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

    private static PlaceOnEntity place(PlaceOn surface) {
        return surface == PlaceOn.FIXED ? PlaceOnEntity.fixed(40) : PlaceOnEntity.of(surface);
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
        void filesWritesTheStep() {
            var structure = structureOf("\"step\": \"top_layer_modification\"");

            assertEquals("top_layer_modification", structure.get("step").getAsString());
        }

        @Test
        void filesWritesTheMonsterSpawnMarginOnlyWhenAsked() {
            var asked = structureOf("\"noMonsterSpawns\": 0");

            assertEquals(0, asked.get("no_monster_spawns").getAsInt());
            assertFalse(structureOf("\"yOffset\": 0").has("no_monster_spawns"));
        }

        private JsonObject structureOf(String fields) {
            return filesOf(fields, "worldgen/structure/hut.json");
        }

        private JsonObject filesOf(String fields, String file) {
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
                    files(
                            "steadings",
                            new LandmarkSnapshotEntity(
                                    List.of(new LoadedLandmarkEntity(landmark, Map.of(), Map.of())),
                                    Map.of(),
                                    List.of())),
                    file);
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
                    files(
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
                    files(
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
            Map<String, byte[]> files = files(PlaceOn.GROUND, Map.of());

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
            assertEquals("ground", structure.get("place_on").getAsString());
            assertFalse(structure.has("height"));
            assertEquals(3, structure.get("y_offset").getAsInt());
            JsonObject placement =
                    json(files, "worldgen/structure_set/hut.json").getAsJsonObject("placement");
            // A square of 30 chunks, its spot at least 20 from the next square's.
            assertEquals(30, placement.get("spacing").getAsInt());
            assertEquals(19, placement.get("separation").getAsInt());
            assertEquals("hut".hashCode() & Integer.MAX_VALUE, placement.get("salt").getAsInt());
            assertFalse(placement.has("frequency"));
        }

        @Test
        void filesKeepsAGridWiderThanItsSeparationAtTheSmallestSpacing() {
            JsonObject placement =
                    filesOf("\"spacing\": 1", "worldgen/structure_set/hut.json")
                            .getAsJsonObject("placement");

            assertEquals(1, placement.get("spacing").getAsInt());
            assertEquals(0, placement.get("separation").getAsInt());
        }

        @Test
        void filesRoundsTheGridDownForAnOddSpacingAndStaysInsideMinecraftsLimit() {
            Map.of(3, 4, 2730, 4095)
                    .forEach((spacing, grid) -> {
                        JsonObject placement =
                                filesOf(
                                                "\"spacing\": " + spacing,
                                                "worldgen/structure_set/hut.json")
                                        .getAsJsonObject("placement");

                        assertEquals(grid, placement.get("spacing").getAsInt());
                        assertEquals(spacing - 1, placement.get("separation").getAsInt());
                    });
        }

        @Test
        void filesNamesTheSurfaceAndLeavesTheGroundUnderADockAlone() {
            Map.of("water", "none", "sea_floor", "beard_thin")
                    .forEach((surface, adaptation) -> {
                        JsonObject structure =
                                filesOf(
                                        "\"placeOn\": \"" + surface + "\"",
                                        "worldgen/structure/hut.json");

                        assertEquals(surface, structure.get("place_on").getAsString());
                        assertEquals(adaptation, structure.get("terrain_adaptation").getAsString());
                    });
        }

        @Test
        void filesWritesWhatIsClearedOnlyWhenSomethingIsAsked() {
            assertEquals(
                    "{\"above\":30,\"below\":0,\"sides\":4}",
                    filesOf(
                                    "\"clear\": {\"above\": 30, \"sides\": 4}",
                                    "worldgen/structure/hut.json")
                            .get("clear")
                            .toString());
            assertFalse(filesOf("\"clear\": {}", "worldgen/structure/hut.json").has("clear"));
        }

        @Test
        void filesWritesWhatIsKeptOutOnlyWhenItDiffers() {
            var changed =
                    filesOf(
                            "\"keepOut\": [\"lakes\", \"ores\"], \"keepOutMargin\": 3",
                            "worldgen/structure/hut.json");

            assertEquals(
                    "{\"kinds\":[\"ores\",\"lakes\"],\"margin\":3}",
                    changed.get("keep_out").toString());
            assertEquals(
                    "{\"kinds\":[]}",
                    filesOf("\"keepOut\": []", "worldgen/structure/hut.json")
                            .get("keep_out")
                            .toString());
            assertFalse(
                    filesOf(
                                    "\"keepOut\": [\"lakes\", \"springs\", \"ores\"]",
                                    "worldgen/structure/hut.json")
                            .has("keep_out"));
            assertEquals(
                    "{\"kinds\":[\"ores\",\"springs\",\"lakes\"],\"margin\":0}",
                    filesOf("\"keepOutMargin\": 0", "worldgen/structure/hut.json")
                            .get("keep_out")
                            .toString());
        }

        @Test
        void filesWritesTheFoundationWholeAndOnlyWhenItDiffers() {
            var changed =
                    filesOf(
                            "\"foundation\": {\"blocks\": [\"a:b\"]}",
                            "worldgen/structure/hut.json");

            assertEquals(
                    "{\"style\":\"natural\",\"depth\":24,\"slope\":1,\"blocks\":[\"a:b\"]}",
                    changed.get("foundation").toString());
            assertFalse(
                    filesOf("\"foundation\": {}", "worldgen/structure/hut.json").has("foundation"));
        }

        @Test
        void filesMakesEveryBiomeEntryOptional() {
            var values =
                    json(files(PlaceOn.FIXED, Map.of()), "tags/worldgen/biome/landmark/hut.json")
                            .getAsJsonArray("values");

            assertEquals(2, values.size());
            values.forEach(
                    value -> assertFalse(value.getAsJsonObject().get("required").getAsBoolean()));
        }

        @Test
        void filesWritesTheHeightOnlyForAFixedOne() {
            JsonObject structure =
                    json(files(PlaceOn.FIXED, Map.of()), "worldgen/structure/hut.json");

            assertEquals("fixed", structure.get("place_on").getAsString());
            assertEquals(40, structure.get("height").getAsInt());
        }

        @Test
        void filesWritesSmoothTerrainAsMinecraftsThinBeard() {
            assertEquals(
                    "beard_thin",
                    filesOf("\"spacing\": 8", "worldgen/structure/hut.json")
                            .get("terrain_adaptation")
                            .getAsString());
        }

        @Test
        void filesPutsTheResidentsWithTheStructure() {
            var files =
                    files(
                            PlaceOn.FIXED,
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
                            PlaceOnEntity.of(PlaceOn.SEA_FLOOR),
                            TerrainShaping.SMOOTH,
                            0,
                            Map.of(),
                            Map.of(),
                            com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE,
                            AnchorSettingsEntity.NONE,
                            BuildingEntity.DEFAULT,
                            Optional.empty());
            LandmarkEntity second =
                    new LandmarkEntity(
                            "b",
                            true,
                            List.of(new VariantEntity("any.nbt", 1, PositionsEntity.NONE)),
                            List.of("minecraft:desert"),
                            30,
                            PlaceOnEntity.fixed(40),
                            TerrainShaping.BURY,
                            0,
                            Map.of(),
                            Map.of(),
                            com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE,
                            AnchorSettingsEntity.NONE,
                            BuildingEntity.DEFAULT,
                            Optional.empty());

            var files =
                    files(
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
                    "beard_thin",
                    json(files, "worldgen/structure/a.json")
                            .get("terrain_adaptation")
                            .getAsString());
            assertEquals(
                    "bury",
                    json(files, "worldgen/structure/b.json")
                            .get("terrain_adaptation")
                            .getAsString());
            assertArrayEquals(new byte[] {2}, files.get("structure/b/any.nbt"));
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
                            PlaceOnEntity.fixed(40),
                            TerrainShaping.NONE,
                            0,
                            Map.of(),
                            Map.of(
                                    "treasure",
                                    "minecraft:chests/simple_dungeon",
                                    "supplies",
                                    "steadings:camp/supplies"),
                            com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE,
                            AnchorSettingsEntity.NONE,
                            BuildingEntity.DEFAULT,
                            Optional.empty());

            var files =
                    files(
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
                    json(files(PlaceOn.FIXED, Map.of()), "worldgen/structure/hut.json")
                            .has("loot"));
        }

        @Test
        void filesPutsLootTablesWhereMinecraftLooksEvenWithoutALandmark() {
            var files =
                    files(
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
                    files("steadings", new LandmarkSnapshotEntity(List.of(), Map.of(), List.of())));
        }

        @Test
        void filesAddsReactionsOnlyWhenThereAreSome() {
            assertFalse(
                    json(files(PlaceOn.FIXED, Map.of()), "worldgen/structure/hut.json")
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
                            PlaceOnEntity.fixed(40),
                            TerrainShaping.NONE,
                            0,
                            Map.of(),
                            Map.of(),
                            reactions,
                            AnchorSettingsEntity.NONE,
                            BuildingEntity.DEFAULT,
                            Optional.empty());
            var files =
                    files(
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
                    json(files(PlaceOn.FIXED, Map.of()), "worldgen/structure/hut.json")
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
                            PlaceOnEntity.fixed(40),
                            TerrainShaping.NONE,
                            0,
                            Map.of(),
                            Map.of(),
                            com.steadings.features.reaction.domain.entities.ReactionsEntity.NONE,
                            anchor,
                            BuildingEntity.DEFAULT,
                            Optional.empty());
            var files =
                    files(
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
