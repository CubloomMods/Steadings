package com.steadings.features.landmark.data.parsers;

import static com.steadings.core.constants.Constants.Landmark.ANY_TERRAIN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.steadings.core.constants.Enums.BuildingRotation;
import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.DecorationStep;
import com.steadings.core.constants.Enums.Facing;
import com.steadings.core.constants.Enums.Protection;
import com.steadings.core.constants.Enums.SurfaceHeightmap;
import com.steadings.core.constants.Enums.TerrainAdaptation;
import com.steadings.core.errors.exceptions.FailureException;
import com.steadings.core.errors.failures.InvalidFailure;
import com.steadings.core.errors.failures.UnreadableFailure;
import com.steadings.features.landmark.data.dtos.ParsedLandmarkDto;
import com.steadings.features.landmark.domain.entities.BuildingEntity;
import com.steadings.features.landmark.domain.entities.ExclusionZoneEntity;
import com.steadings.features.landmark.domain.entities.LandmarkEntity;
import com.steadings.features.landmark.domain.entities.PositionsEntity;
import com.steadings.features.landmark.domain.entities.VariantEntity;
import com.steadings.features.resident.domain.entities.MannerEntity;
import com.steadings.features.resident.domain.entities.ResidentPolicyEntity;
import com.steadings.shared.domain.entities.PointEntity;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class LandmarkParserTest {
    private static final String MINIMAL =
            "\"template\": \"a.nbt\", \"biomes\": [\"minecraft:plains\"]";

    private final LandmarkParser parser =
            new LandmarkParser(snbt -> {
                if (!snbt.startsWith("{"))
                    throw FailureException.unreadable("expected a compound", null);
                return snbt.contains("UUID") ? Set.of("UUID", "Age") : Set.of("Age");
            });

    private ParsedLandmarkDto parse(String id, String fields) {
        return parser.parse(id, JsonParser.parseString("{" + fields + "}").getAsJsonObject());
    }

    private ParsedLandmarkDto variants(String list) {
        return parse("hut", "\"biomes\": [\"minecraft:plains\"], \"variants\": " + list);
    }

    private ParsedLandmarkDto resident(String fields) {
        return parse(
                "hut",
                MINIMAL
                        + ", \"residents\": {\"guard\": {\"entity\": \"minecraft:iron_golem\""
                        + fields
                        + "}}");
    }

    private ResidentPolicyEntity policyOf(ParsedLandmarkDto parsed) {
        return parsed.landmark().orElseThrow().residents().get("guard").policy();
    }

    @Nested
    @DisplayName("Method parse() behaves correctly")
    class ParseMethod {
        @Test
        void parseReportsAnUnknownFleeSetting() {
            var parsed = resident(", \"flee\": {\"far\": 3}");

            assertTrue(parsed.landmark().isPresent());
            assertEquals(1, parsed.problems().size());
            assertTrue(parsed.problems().get(0).contains("far"));
        }

        @Test
        void parseGivesAResidentTheUsualMannerAndReadsAWrittenOne() {
            var plain = policyOf(resident("")).manner();
            var written =
                    policyOf(
                                    resident(
                                            ", \"facing\": \"south\", \"homeSpeed\": 0.5, \"chaseRange\": 32,"
                                                    + " \"flee\": {\"near\": 8, \"away\": 24, \"speed\": 2}"))
                            .manner();

            assertEquals(MannerEntity.USUAL, plain);
            assertEquals(new MannerEntity(Facing.SOUTH, 0.5, 32, 8, 24, 2), written);
        }

        @Test
        void parseRejectsAMannerValueOutOfBounds() {
            for (String field :
                    List.of(
                            "\"facing\": \"up\"",
                            "\"homeSpeed\": 0",
                            "\"homeSpeed\": 4",
                            "\"chaseRange\": 129",
                            "\"flee\": 16",
                            "\"flee\": {\"near\": 0}",
                            "\"flee\": {\"away\": 2.5}",
                            "\"flee\": {\"speed\": \"fast\"}")) {
                assertTrue(resident(", " + field).landmark().isEmpty(), field);
            }
        }

        @Test
        void parseGivesTheUsualBuildingSettingsWhenNoneAreWritten() {
            assertEquals(
                    BuildingEntity.DEFAULT,
                    parse("hut", MINIMAL).landmark().orElseThrow().building());
        }

        @Test
        void parseReadsTheBuildingSettings() {
            var landmark =
                    parse(
                                    "hut",
                                    MINIMAL
                                            + ", \"rotation\": \"east\", \"step\": \"underground_structures\","
                                            + " \"lakeMargin\": -1")
                            .landmark()
                            .orElseThrow();

            assertEquals(
                    new BuildingEntity(
                            BuildingRotation.EAST, DecorationStep.UNDERGROUND_STRUCTURES, -1),
                    landmark.building());
        }

        @Test
        void parseRejectsAWrongBuildingSetting() {
            for (String field :
                    List.of(
                            "\"rotation\": \"up\"",
                            "\"step\": \"later\"",
                            "\"lakeMargin\": -2",
                            "\"lakeMargin\": 17")) {
                assertTrue(parse("hut", MINIMAL + ", " + field).landmark().isEmpty(), field);
            }
        }

        @Test
        void parseTakesAnInstalledTemplatesIdBesideAFileName() {
            var landmark =
                    variants("[{\"template\": \"minecraft:igloo/top\"}, {\"template\": \"a.nbt\"}]")
                            .landmark()
                            .orElseThrow();

            assertEquals(
                    List.of(true, false),
                    landmark.variants().stream().map(VariantEntity::installed).toList());
            assertEquals("minecraft:igloo/top", landmark.variants().get(0).name());
        }

        @Test
        void parseRejectsAWrongInstalledTemplateId() {
            for (String template :
                    List.of(
                            "Mod:house",
                            "mod:",
                            ":house",
                            "mod:house.nbt",
                            "mod:ho use",
                            "mod:../house",
                            "mod:a/./b",
                            "mod:a/..")) {
                assertTrue(
                        parse(
                                        "hut",
                                        "\"biomes\": [\"minecraft:plains\"], \"template\": \""
                                                + template
                                                + "\"")
                                .landmark()
                                .isEmpty(),
                        template);
            }
        }

        @Test
        void parseRejectsAWrongAnchorPositionInAVariant() {
            for (String at :
                    List.of(
                            "{\"anchor\": [1, 0]}",
                            "{\"anchor\": null}",
                            "{\"anchor\": \"1 0 2\"}",
                            "{\"anchor\": [1, 0, 2], \"loot\": {\"a\": [[1, 0, 2]]}}")) {
                var parsed =
                        parse(
                                "hut",
                                "\"biomes\": [\"minecraft:plains\"], \"loot\": {\"a\": {\"table\": \"x:y\"}},"
                                        + " \"variants\": [{\"template\": \"a.nbt\", \"at\": "
                                        + at
                                        + "}]");

                assertTrue(parsed.landmark().isEmpty(), at);
            }
        }

        @Test
        void parseReadsTheAnchorsPositionForOneTemplateAndForEachVariant() {
            var single = parse("hut", MINIMAL + ", \"anchor\": {\"at\": [1, 0, 2]}");
            var variant =
                    parse(
                            "hut",
                            "\"biomes\": [\"minecraft:plains\"], \"variants\": [{\"template\": \"a.nbt\","
                                    + " \"at\": {\"anchor\": [3, 1, 3]}}]");

            assertEquals(List.of(), single.problems());
            assertEquals(
                    Optional.of(new PointEntity(1, 0, 2)),
                    single.landmark().orElseThrow().variants().get(0).at().anchor());
            assertEquals(
                    Optional.of(new PointEntity(3, 1, 3)),
                    variant.landmark().orElseThrow().variants().get(0).at().anchor());
        }

        @Test
        void parseRejectsAWrongSharedOrOccupiedAnchorPosition() {
            for (String fields :
                    List.of(
                            MINIMAL + ", \"anchor\": {\"at\": [1, 0]}",
                            "\"biomes\": [\"minecraft:plains\"], \"variants\": [{\"template\": \"a.nbt\"}],"
                                    + " \"anchor\": {\"at\": [1, 0, 2]}",
                            MINIMAL
                                    + ", \"anchor\": {\"at\": [1, 0, 2]}, \"loot\": {\"a\": {\"table\":"
                                    + " \"x:y\", \"at\": [[1, 0, 2]]}}")) {
                assertTrue(parse("hut", fields).landmark().isEmpty(), fields);
            }
        }

        @Test
        void parseReadsAVariantsLootAndRejectsASharedOrDoubledPosition() {
            String head =
                    "\"biomes\": [\"minecraft:plains\"], \"loot\": {\"a\": {\"table\": \"x:y\"}, \"b\":"
                            + " {\"table\": \"x:y\"}}, \"variants\": [{\"template\": \"a.nbt\", \"at\": {\"loot\": ";

            var good = parse("hut", head + "{\"a\": [[1, 1, 1]], \"ghost\": [[0, 0, 0]]}}}]");
            var doubled = parse("hut", head + "{\"a\": [[1, 1, 1]], \"b\": [[1, 1, 1]]}}}]");
            var shared =
                    parse(
                            "hut",
                            "\"biomes\": [\"minecraft:plains\"], \"variants\": [{\"template\": \"a.nbt\"}],"
                                    + " \"loot\": {\"a\": {\"table\": \"x:y\", \"at\": [[1, 1, 1]]}}");

            assertEquals(
                    Map.of("a", List.of(new PointEntity(1, 1, 1))),
                    good.landmark().orElseThrow().variants().get(0).at().loot());
            assertEquals(1, good.problems().size());
            assertTrue(doubled.landmark().isEmpty());
            assertTrue(doubled.problems().get(0).contains("same container"));
            assertTrue(shared.landmark().isEmpty());
        }

        @Test
        void parseWarnsAboutAPositionForNoResidentAndAnUnknownAtField() {
            var parsed =
                    variants(
                            "[{\"template\": \"a.nbt\", \"at\": {\"residents\": {\"ghost\": [[0, 0, 0]]},"
                                    + " \"doors\": 1}}]");

            assertTrue(parsed.landmark().isPresent());
            assertEquals(Map.of(), parsed.landmark().get().variants().get(0).at().residents());
            assertEquals(2, parsed.problems().size());
        }

        @Test
        void parseRejectsAnAtThatIsNotAnObjectOfPositions() {
            for (String at :
                    List.of("[]", "{\"residents\": []}", "{\"residents\": {\"guard\": null}}")) {
                var parsed =
                        parse(
                                "hut",
                                "\"biomes\": [\"minecraft:plains\"], \"residents\": {\"guard\": {\"entity\":"
                                        + " \"a:b\"}}, \"variants\": [{\"template\": \"a.nbt\", \"at\": "
                                        + at
                                        + "}]");

                assertTrue(parsed.landmark().isEmpty(), at);
            }
        }

        @Test
        void parseReadsAResidentsPositionsForASingleTemplate() {
            var variant =
                    resident(", \"at\": [[4, 1, 2], [0, 0, 0]]")
                            .landmark()
                            .orElseThrow()
                            .variants()
                            .get(0);

            assertEquals(
                    List.of(new PointEntity(4, 1, 2), new PointEntity(0, 0, 0)),
                    variant.at().residents().get("guard"));
        }

        @Test
        void parseRejectsAPositionThatIsNotThreeWholeNumbersFromZero() {
            for (String at :
                    List.of(
                            "[]",
                            "[4, 1, 2]",
                            "[[4, 1]]",
                            "[[4, 1.5, 2]]",
                            "[[-1, 0, 0]]",
                            "[[\"4\", 1, 2]]",
                            "[[1, 1, 1], [1, 1, 1]]")) {
                assertTrue(resident(", \"at\": " + at).landmark().isEmpty(), at);
            }
        }

        @Test
        void parseReadsPositionsFromEachVariant() {
            var landmark =
                    parse(
                                    "hut",
                                    "\"biomes\": [\"minecraft:plains\"], \"residents\": {\"guard\":"
                                            + " {\"entity\": \"a:b\"}}, \"variants\": [{\"template\":"
                                            + " \"a.nbt\", \"at\": {\"residents\": {\"guard\": [[1, 2, 3]],"
                                            + " \"cook\": [[0, 0, 0]]}}}, {\"template\": \"b.nbt\"}]")
                            .landmark()
                            .orElseThrow();

            assertEquals(
                    Map.of("guard", List.of(new PointEntity(1, 2, 3))),
                    landmark.variants().get(0).at().residents());
            assertEquals(Map.of(), landmark.variants().get(1).at().residents());
        }

        @Test
        void parseRejectsAResidentPositionSharedByVariants() {
            var parsed =
                    parse(
                            "hut",
                            "\"biomes\": [\"minecraft:plains\"], \"variants\": [{\"template\": \"a.nbt\"}],"
                                    + " \"residents\": {\"guard\": {\"entity\": \"a:b\", \"at\": [[1, 1, 1]]}}");

            assertTrue(parsed.landmark().isEmpty());
        }

        @Test
        void parseReadsTheShippedExampleWithoutProblems() throws IOException {
            String file = Files.readString(Path.of("examples/outpost/landmarks/outpost.json"));

            ParsedLandmarkDto parsed =
                    new LandmarkParser(snbt -> Set.of())
                            .parse("outpost", JsonParser.parseString(file).getAsJsonObject());

            assertEquals(List.of(), parsed.problems());
            assertTrue(parsed.landmark().isPresent());
        }

        @Test
        void parsePlacesEveryResidentOfTheShippedExample() throws IOException {
            String file = Files.readString(Path.of("examples/outpost/landmarks/outpost.json"));

            LandmarkEntity landmark =
                    parser.parse("outpost", JsonParser.parseString(file).getAsJsonObject())
                            .landmark()
                            .orElseThrow();

            assertEquals(
                    landmark.residents().keySet(),
                    landmark.variants().get(0).at().residents().keySet());
        }

        @Test
        void parseReturnsAnInvalidFailureForABadValueAndAnUnreadableOneForBrokenNbt() {
            ParsedLandmarkDto bad = parse("hut", MINIMAL + ", \"spacing\": 0");
            ParsedLandmarkDto broken = resident(", \"nbt\": \"broken\"");

            assertInstanceOf(InvalidFailure.class, bad.failure().orElseThrow());
            assertInstanceOf(UnreadableFailure.class, broken.failure().orElseThrow());
        }

        @Test
        void parseGivesAMinimalLandmarkTheDefaults() {
            ParsedLandmarkDto parsed = parse("hut", MINIMAL);

            LandmarkEntity landmark = parsed.landmark().orElseThrow();
            assertEquals(List.of(), parsed.problems());
            assertTrue(landmark.enabled());
            assertEquals(32, landmark.spacing());
            assertEquals(8, landmark.separation());
            assertEquals("hut".hashCode() & Integer.MAX_VALUE, landmark.salt());
            assertEquals(1.0F, landmark.frequency());
            assertEquals(TerrainAdaptation.BEARD_THIN, landmark.terrainAdaptation());
            assertEquals(SurfaceHeightmap.WORLD_SURFACE_WG, landmark.heightmap());
            assertEquals(0, landmark.yOffset());
            assertEquals(
                    List.of(new VariantEntity("a.nbt", 1, PositionsEntity.NONE)),
                    landmark.variants());
            assertEquals(10, landmark.maxHeightDifference());
            assertEquals(4, landmark.minDistance());
            assertFalse(landmark.allowWater());
            assertTrue(landmark.residents().isEmpty());
            assertTrue(landmark.loot().isEmpty());
        }

        @Test
        void parseReadsEverySetting() {
            LandmarkEntity landmark =
                    parse(
                                    "hut",
                                    MINIMAL
                                            + ", \"enabled\": false, \"spacing\": 10, \"separation\": 2, \"salt\": 5,"
                                            + " \"frequency\": 0.5, \"terrainAdaptation\": \"bury\", \"heightmap\": \"none\", \"yOffset\": -20,"
                                            + " \"residents\": {\"trainer\": {\"entity\": \"mod:npc\", \"nbt\": \"{Age:1}\"}}")
                            .landmark()
                            .orElseThrow();

            assertEquals(false, landmark.enabled());
            assertEquals(10, landmark.spacing());
            assertEquals(2, landmark.separation());
            assertEquals(5, landmark.salt());
            assertEquals(0.5F, landmark.frequency());
            assertEquals(TerrainAdaptation.BURY, landmark.terrainAdaptation());
            assertEquals(SurfaceHeightmap.NONE, landmark.heightmap());
            assertEquals(-20, landmark.yOffset());
            assertEquals("mod:npc", landmark.residents().get("trainer").entity());
            assertEquals(Optional.of("{Age:1}"), landmark.residents().get("trainer").nbt());
        }

        @Test
        void parseRejectsAWrongValueAndNamesTheField() {
            String[][] cases = {
                {"spacing", "\"spacing\": 0"},
                {"spacing", "\"spacing\": 2.5"},
                {"spacing", "\"spacing\": \"9\""},
                {"spacing", "\"spacing\": 5000"},
                {"separation", "\"spacing\": 4, \"separation\": 4"},
                {"separation", "\"spacing\": 4"},
                {"salt", "\"salt\": -1"},
                {"frequency", "\"frequency\": 1.5"},
                {"enabled", "\"enabled\": \"yes\""},
                {"terrainAdaptation", "\"terrainAdaptation\": \"flat\""},
                {"heightmap", "\"heightmap\": 3"},
                {"yOffset", "\"yOffset\": 9000"},
                {"residents", "\"residents\": []"},
                {"Trainer", "\"residents\": {\"Trainer\": {\"entity\": \"a:b\"}}"},
                {"entity", "\"residents\": {\"a\": {\"entity\": \"villager\"}}"},
                {"nbt", "\"residents\": {\"a\": {\"entity\": \"a:b\", \"nbt\": {}}}"},
                {"nbt", "\"residents\": {\"a\": {\"entity\": \"a:b\", \"nbt\": \"oops\"}}"}
            };
            for (String[] bad : cases) {
                ParsedLandmarkDto parsed = parse("hut", MINIMAL + ", " + bad[1]);

                assertTrue(parsed.landmark().isEmpty(), bad[1]);
                assertTrue(
                        parsed.problems().get(0).contains(bad[0]),
                        bad[1] + " -> " + parsed.problems());
            }
        }

        @Test
        void parseGivesResidentsNoRespawnUnlessADelayIsSet() {
            String residents =
                    ", \"residents\": {\"a\": {\"entity\": \"a:b\"}, \"b\": {\"entity\": \"a:b\", \"respawnSeconds\": 1}}";

            LandmarkEntity landmark = parse("hut", MINIMAL + residents).landmark().orElseThrow();

            assertEquals(Optional.empty(), landmark.residents().get("a").respawnSeconds());
            assertEquals(Optional.of(1), landmark.residents().get("b").respawnSeconds());
        }

        @Test
        void parseAcceptsOnlyAWholeRespawnDelayAboveZero() {
            for (String bad : new String[] {"0", "-5", "1.5", "\"10\"", "null", "31536001"}) {
                ParsedLandmarkDto parsed =
                        parse(
                                "hut",
                                MINIMAL
                                        + ", \"residents\": {\"a\": {\"entity\": \"a:b\", \"respawnSeconds\": "
                                        + bad
                                        + "}}");

                assertTrue(parsed.landmark().isEmpty(), bad);
                assertTrue(
                        parsed.problems().get(0).contains("resident 'a': \"respawnSeconds\""),
                        parsed.problems().toString());
            }
        }

        @Test
        void parseRequiresATemplateAndBiomes() {
            assertTrue(parse("hut", "\"biomes\": [\"minecraft:plains\"]").landmark().isEmpty());
            assertTrue(
                    parse("hut", "\"template\": \"a.schem\", \"biomes\": [\"minecraft:plains\"]")
                            .landmark()
                            .isEmpty());
            assertTrue(parse("hut", "\"template\": \"a.nbt\"").landmark().isEmpty());
            assertTrue(
                    parse("hut", "\"template\": \"a.nbt\", \"biomes\": []").landmark().isEmpty());
            assertTrue(
                    parse("hut", "\"template\": \"a.nbt\", \"biomes\": [\"plains\"]")
                            .landmark()
                            .isEmpty());
            assertTrue(
                    parse("hut", "\"template\": \"a.nbt\", \"biomes\": [\"#minecraft:is_forest\"]")
                            .landmark()
                            .isPresent());
        }

        @Test
        void parseReadsVariantsInOrderWithWeightOneByDefault() {
            ParsedLandmarkDto parsed =
                    variants(
                            "[{\"template\": \"b.nbt\"}, {\"template\": \"old/a-1.v2.nbt\", \"weight\": 10000}]");

            assertEquals(
                    List.of(
                            new VariantEntity("b.nbt", 1, PositionsEntity.NONE),
                            new VariantEntity("old/a-1.v2.nbt", 10_000, PositionsEntity.NONE)),
                    parsed.landmark().orElseThrow().variants());
            assertEquals("old/a-1.v2", parsed.landmark().orElseThrow().variants().get(1).name());
            assertEquals(List.of(), parsed.problems());
        }

        @Test
        void parseSkipsTheLandmarkAndNamesAnInvalidVariantOrWeight() {
            String ok = "{\"template\": \"a.nbt\"}, ";
            for (String weight : new String[] {"0", "-1", "1.5", "\"2\"", "10001", "null"}) {
                ParsedLandmarkDto parsed =
                        variants(
                                "["
                                        + ok
                                        + "{\"template\": \"b.nbt\", \"weight\": "
                                        + weight
                                        + "}]");

                assertTrue(parsed.landmark().isEmpty(), weight);
                assertTrue(
                        parsed.problems().get(0).startsWith("variant 2: \"weight\""),
                        parsed.problems().toString());
            }
            for (String list :
                    new String[] {
                        "[]",
                        "{}",
                        "\"a.nbt\"",
                        "[\"a.nbt\"]",
                        "[{}]",
                        "[{\"template\": \"a\"}]",
                        "[" + ok + "{\"template\": \"a.nbt\", \"weight\": 2}]"
                    }) {
                assertTrue(variants(list).landmark().isEmpty(), list);
            }
        }

        @Test
        void parseRequiresExactlyOneOfTemplateAndVariants() {
            ParsedLandmarkDto both =
                    parse("hut", MINIMAL + ", \"variants\": [{\"template\": \"a.nbt\"}]");

            assertTrue(both.landmark().isEmpty());
            assertEquals("set either \"template\" or \"variants\"", both.problems().get(0));
        }

        @Test
        void parseAcceptsOnlyARelativeTemplatePathInsideTheFolder() {
            for (String path :
                    new String[] {
                        "../a.nbt",
                        "a/../b.nbt",
                        "./a.nbt",
                        "/a.nbt",
                        "C:/a.nbt",
                        "a\\\\b.nbt",
                        "My Hut.nbt",
                        "Hut.nbt",
                        "a//b.nbt"
                    }) {
                assertTrue(
                        parse(
                                        "hut",
                                        "\"biomes\": [\"minecraft:plains\"], \"template\": \""
                                                + path
                                                + "\"")
                                .landmark()
                                .isEmpty(),
                        path);
            }
            assertTrue(
                    parse(
                                    "hut",
                                    "\"biomes\": [\"minecraft:plains\"], \"template\": \"a/.b/..c.nbt\"")
                            .landmark()
                            .isPresent());
        }

        @Test
        void parseReadsAndBoundsTheTerrainAndDistanceRules() {
            LandmarkEntity landmark =
                    parse("hut", MINIMAL + ", \"maxHeightDifference\": -1, \"minDistance\": 0")
                            .landmark()
                            .orElseThrow();

            assertEquals(ANY_TERRAIN, landmark.maxHeightDifference());
            assertEquals(0, landmark.minDistance());
            assertTrue(
                    parse("hut", MINIMAL + ", \"maxHeightDifference\": 384, \"minDistance\": 16")
                            .landmark()
                            .isPresent());
            for (String bad :
                    new String[] {
                        "\"maxHeightDifference\": -2",
                        "\"maxHeightDifference\": 385",
                        "\"minDistance\": -1",
                        "\"minDistance\": 17"
                    }) {
                assertTrue(parse("hut", MINIMAL + ", " + bad).landmark().isEmpty(), bad);
            }
        }

        @Test
        void parseDropsTheTerrainCheckWithoutAHeightmap() {
            assertEquals(
                    ANY_TERRAIN,
                    parse("hut", MINIMAL + ", \"heightmap\": \"none\"")
                            .landmark()
                            .orElseThrow()
                            .maxHeightDifference());

            ParsedLandmarkDto asked =
                    parse("hut", MINIMAL + ", \"heightmap\": \"none\", \"maxHeightDifference\": 3");

            assertEquals(ANY_TERRAIN, asked.landmark().orElseThrow().maxHeightDifference());
            assertEquals(1, asked.problems().size());
        }

        @Test
        void parseSkipsWaterUnlessAllowedAndOnlyForTheSurfaceHeightmap() {
            assertTrue(
                    parse("hut", MINIMAL + ", \"allowWater\": true")
                            .landmark()
                            .orElseThrow()
                            .allowWater());
            assertTrue(parse("hut", MINIMAL + ", \"allowWater\": 1").landmark().isEmpty());
            for (String heightmap : new String[] {"ocean_floor_wg", "none"}) {
                ParsedLandmarkDto asked =
                        parse(
                                "hut",
                                MINIMAL
                                        + ", \"heightmap\": \""
                                        + heightmap
                                        + "\", \"allowWater\": false");

                assertTrue(asked.landmark().orElseThrow().allowWater(), heightmap);
                assertEquals(1, asked.problems().size(), heightmap);
            }
        }

        @Test
        void parseRefusesAnInvalidFileName() {
            assertTrue(parse("My Hut", MINIMAL).landmark().isEmpty());
        }

        @Test
        void parseReportsUnknownFieldsAndProtectedKeysButKeepsTheLandmark() {
            ParsedLandmarkDto parsed =
                    parse(
                            "hut",
                            MINIMAL
                                    + ", \"spacng\": 3, \"residents\": {\"a\": {\"entity\": \"a:b\", \"nbt\": \"{UUID:1}\", \"name\": 1}}");

            assertTrue(parsed.landmark().isPresent());
            assertEquals(3, parsed.problems().size(), parsed.problems().toString());
        }

        @Test
        void parseAcceptsTheLimitsThemselves() {
            for (String fields :
                    new String[] {
                        "\"spacing\": 1, \"separation\": 0",
                        "\"spacing\": 4096, \"separation\": 4095",
                        "\"salt\": 0",
                        "\"frequency\": 0",
                        "\"yOffset\": -2000",
                        "\"yOffset\": 2000"
                    }) {
                assertTrue(parse("hut", MINIMAL + ", " + fields).landmark().isPresent(), fields);
            }
        }

        @Test
        void parseRefusesValuesJustOutsideTheLimitsAndNulls() {
            for (String fields :
                    new String[] {
                        "\"frequency\": -0.1",
                        "\"yOffset\": -2001",
                        "\"spacing\": 4097",
                        "\"spacing\": null",
                        "\"residents\": {\"a\": null}",
                        "\"residents\": {\"good\": {\"entity\": \"a:b\"}, \"bad\": {}}"
                    }) {
                assertTrue(parse("hut", MINIMAL + ", " + fields).landmark().isEmpty(), fields);
            }
            assertTrue(
                    parse("hut", "\"template\": \"a.nbt\", \"biomes\": [1]").landmark().isEmpty());
            assertTrue(parse("", MINIMAL).landmark().isEmpty());
        }

        @Test
        void parseRequiresAnExclusionZoneSetAndAnAcceptedChunkCount() {
            String set = "\"exclusionZone\": {\"otherSet\": \"minecraft:villages\"";

            assertEquals(
                    Optional.of(new ExclusionZoneEntity("minecraft:villages", 16)),
                    parse("hut", MINIMAL + ", " + set + ", \"chunkCount\": 16}")
                            .landmark()
                            .orElseThrow()
                            .exclusionZone());
            assertEquals(
                    Optional.empty(),
                    parse("hut", MINIMAL).landmark().orElseThrow().exclusionZone());
            for (String bad :
                    new String[] {
                        set + "}",
                        set + ", \"chunkCount\": 0}",
                        set + ", \"chunkCount\": 17}",
                        "\"exclusionZone\": {\"chunkCount\": 4}",
                        "\"exclusionZone\": \"minecraft:villages\""
                    }) {
                assertTrue(parse("hut", MINIMAL + ", " + bad).landmark().isEmpty(), bad);
            }
        }

        @Test
        void parseKeepsAResidentNativeWithoutPolicyFields() {
            ParsedLandmarkDto parsed = resident("");

            assertEquals(ResidentPolicyEntity.NATIVE, policyOf(parsed));
            assertEquals(List.of(), parsed.problems());
        }

        @Test
        void parseReadsEveryPolicyField() {
            ParsedLandmarkDto parsed =
                    resident(
                            ", \"combat\": \"defensive\", \"homeRadius\": 24, "
                                    + "\"protectFrom\": [\"hostile_mobs\", \"players\", \"environment\"], \"dropLoot\": false");

            assertEquals(
                    new ResidentPolicyEntity(
                            CombatMode.DEFENSIVE,
                            Optional.of(24),
                            Set.of(
                                    Protection.HOSTILE_MOBS,
                                    Protection.PLAYERS,
                                    Protection.ENVIRONMENT),
                            false,
                            MannerEntity.USUAL),
                    policyOf(parsed));
            assertEquals(List.of(), parsed.problems());
        }

        @Test
        void parseAcceptsWrittenDefaultsAndCountsARepeatedProtectionOnce() {
            assertEquals(
                    ResidentPolicyEntity.NATIVE,
                    policyOf(
                            resident(
                                    ", \"combat\": \"native\", \"protectFrom\": [], \"dropLoot\": true")));
            assertEquals(
                    Set.of(Protection.PLAYERS),
                    policyOf(resident(", \"protectFrom\": [\"players\", \"players\"]"))
                            .protectFrom());
        }

        @Test
        void parseAcceptsTheHomeRadiusBounds() {
            assertEquals(Optional.of(4), policyOf(resident(", \"homeRadius\": 4")).homeRadius());
            assertEquals(
                    Optional.of(128), policyOf(resident(", \"homeRadius\": 128")).homeRadius());
        }

        @Test
        void parseSkipsTheLandmarkAndNamesAWrongPolicyValue() {
            Map.of(
                            "\"combat\": \"aggressive\"",
                            "combat",
                            "\"homeRadius\": 3",
                            "homeRadius",
                            "\"homeRadius\": 129",
                            "homeRadius",
                            "\"protectFrom\": \"players\"",
                            "protectFrom",
                            "\"protectFrom\": [\"wolves\"]",
                            "protectFrom",
                            "\"dropLoot\": \"no\"",
                            "dropLoot")
                    .forEach((field, name) -> {
                        ParsedLandmarkDto parsed = resident(", " + field);

                        assertTrue(parsed.landmark().isEmpty(), field);
                        assertTrue(
                                parsed.problems()
                                        .getFirst()
                                        .startsWith("resident 'guard': \"" + name + "\""),
                                field);
                    });
        }

        @Test
        void parseReadsTheLootTablesAndTheirPositions() {
            ParsedLandmarkDto parsed =
                    parse(
                            "hut",
                            MINIMAL
                                    + ", \"loot\": {\"supplies\": {\"table\": \"steadings:camp/supplies\", \"at\":"
                                    + " [[1, 0, 0]]}, \"treasure_2\": {\"table\": \"some_mod:chests/a.b-c\"}}");

            assertEquals(List.of(), parsed.problems());
            LandmarkEntity landmark = parsed.landmark().orElseThrow();
            assertEquals(
                    Map.of(
                            "supplies",
                            "steadings:camp/supplies",
                            "treasure_2",
                            "some_mod:chests/a.b-c"),
                    landmark.loot());
            assertEquals(
                    Map.of("supplies", List.of(new PointEntity(1, 0, 0))),
                    landmark.variants().get(0).at().loot());
        }

        @Test
        void parseRejectsMalformedLootAndSaysWhy() {
            for (String loot :
                    List.of(
                            "[]",
                            "\"minecraft:chests/simple_dungeon\"",
                            "{\"Supplies\": {\"table\": \"a:b\"}}",
                            "{\"supplies\": \"a:b\"}",
                            "{\"supplies\": {\"table\": \"no_namespace\"}}",
                            "{\"supplies\": {\"table\": \"a:B\"}}",
                            "{\"supplies\": {}}",
                            "{\"a\": {\"table\": \"a:b\", \"at\": [[0, 0, 0]]}, \"b\": {\"table\": \"a:b\","
                                    + " \"at\": [[0, 0, 0]]}}")) {
                ParsedLandmarkDto parsed = parse("hut", MINIMAL + ", \"loot\": " + loot);

                assertTrue(parsed.landmark().isEmpty(), loot);
                assertTrue(parsed.problems().get(0).contains("loot"), loot);
            }
        }

        @Test
        void parseTakesAnEmptyLootMappingAsNone() {
            ParsedLandmarkDto parsed = parse("hut", MINIMAL + ", \"loot\": {}");

            assertEquals(List.of(), parsed.problems());
            assertTrue(parsed.landmark().orElseThrow().loot().isEmpty());
        }

        @Test
        void parseSkipsTheLandmarkForAMistakeInReactions() {
            ParsedLandmarkDto parsed =
                    parse("hut", MINIMAL + ", \"reactions\": {\"died\": [{\"onec\": \"player\"}]}");

            assertTrue(parsed.landmark().isEmpty());
            assertTrue(parsed.problems().get(0).contains("onec"));
        }

        @Test
        void parseGivesNoReactionsToALandmarkWithoutThem() {
            assertTrue(parse("hut", MINIMAL).landmark().orElseThrow().reactions().isEmpty());
        }

        @Test
        void parseTreatsAnchorSettingsAsOptional() {
            assertTrue(parse("hut", MINIMAL).landmark().orElseThrow().anchor().isEmpty());

            ParsedLandmarkDto parsed =
                    parse(
                            "hut",
                            MINIMAL + ", \"anchor\": {\"block\": \"minecraft:stone\", \"odd\": 1}");

            assertEquals(
                    Optional.of("minecraft:stone"),
                    parsed.landmark().orElseThrow().anchor().block());
            assertEquals(List.of("anchor: unknown field \"odd\" is ignored"), parsed.problems());
        }

        @Test
        void parseRejectsTheLandmarkForABadAnchorValue() {
            ParsedLandmarkDto parsed = parse("hut", MINIMAL + ", \"anchor\": {\"light\": 99}");

            assertTrue(parsed.landmark().isEmpty());
            assertTrue(parsed.problems().get(0).contains("light"));
        }
    }

    @Nested
    @DisplayName("Method parse() behaves correctly when a field is missing")
    class ParseMissingFields {
        @Test
        void parseNamesWhatAMissingFieldNeeds() {
            String biomes = "\"biomes\": [\"minecraft:plains\"]";
            for (String[] missing :
                    new String[][] {
                        {biomes, "set either \"template\" or \"variants\""},
                        {
                            biomes + ", \"variants\": [{}]",
                            "variant 1: \"template\" must be an installed template's id, such as \"minecraft:igloo/top\", or an .nbt file in the templates folder, with a relative path of lower case letters, digits, '_', '-', '.' and '/'"
                        },
                        {
                            "\"template\": \"a.nbt\"",
                            "\"biomes\" must be a list of biome ids or #tags, such as [\"minecraft:plains\", \"#minecraft:is_forest\"]"
                        },
                        {
                            MINIMAL + ", \"residents\": {\"guard\": {}}",
                            "resident 'guard': \"entity\" must be an id such as \"minecraft:villager\""
                        },
                        {
                            MINIMAL + ", \"loot\": {\"chest\": {}}",
                            "loot 'chest': \"table\" must be a loot table id such as \"minecraft:chests/simple_dungeon\""
                        },
                        {
                            MINIMAL + ", \"exclusionZone\": {\"chunkCount\": 2}",
                            "\"exclusionZone\" must be {\"otherSet\": \"minecraft:villages\", \"chunkCount\": 1 to 16}"
                        },
                    }) {
                assertEquals(
                        missing[1],
                        String.join(" | ", parse("hut", missing[0]).problems()),
                        missing[0]);
            }
        }

        @Test
        void parseKeepsALandmarkWhoseOptionalFieldsAreAllMissing() {
            var parsed = resident("");

            assertTrue(parsed.landmark().isPresent());
            assertEquals(List.of(), parsed.problems());
            assertEquals(
                    Optional.empty(),
                    parsed.landmark().orElseThrow().residents().get("guard").nbt());
        }
    }
}
