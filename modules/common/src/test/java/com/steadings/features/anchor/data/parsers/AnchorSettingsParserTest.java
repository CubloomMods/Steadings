package com.steadings.features.anchor.data.parsers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.steadings.core.constants.Enums.AnchorTool;
import com.steadings.core.constants.Enums.ContactType;
import com.steadings.core.constants.Enums.Side;
import com.steadings.features.anchor.data.formatters.AnchorSettingsFormatter;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.domain.entities.ContactEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AnchorSettingsParserTest {
    private static final String EVERYTHING =
            "{\"block\":\"minecraft:oak_log[axis=x]\",\"hardness\":10.0,\"blastResistance\":6.0,"
                    + "\"tool\":\"axe\",\"light\":7,\"soundsLike\":\"minecraft:white_wool\",\"ambientSound\":\"minecraft:block.beacon.ambient\","
                    + "\"particle\":\"minecraft:end_rod\",\"contact\":{\"top\":{\"type\":\"fire\",\"damage\":2.0}},\"sink\":2,\"drops\":\"steadings:camp/spoils\","
                    + "\"flammable\":false,\"quicksand\":true"
                    + "}";

    private final List<String> problems = new ArrayList<>();

    private AnchorSettingsEntity parse(String json) {
        return AnchorSettingsParser.parse(JsonParser.parseString(json), problems::add);
    }

    @Nested
    @DisplayName("Method parse() behaves correctly")
    class ParseMethod {
        @Test
        void parseReadsKeepAndSavesItAgain() {
            var settings = AnchorSettingsParser.saved("{\"block\":\"keep\"}", problem -> {});

            assertTrue(settings.keepsBlock());
            assertEquals("{\"block\":\"keep\"}", AnchorSettingsFormatter.json(settings));
        }

        @Test
        void parseDoesNotTakeANamedBlockAsKept() {
            var settings =
                    AnchorSettingsParser.saved("{\"block\":\"minecraft:stone\"}", problem -> {});

            assertFalse(settings.keepsBlock());
        }

        @Test
        void parseRejectsAnyOtherSpellingOfKeep() {
            for (String block : new String[] {"\"Keep\"", "true"}) {
                var settings =
                        AnchorSettingsParser.saved("{\"block\":" + block + "}", problem -> {});

                assertTrue(settings.isEmpty(), block);
            }
        }

        @Test
        void parseAcceptsTheLowestAndHighestValues() {
            var low =
                    parse(
                            "{\"contact\": {\"top\": {\"type\": \"fire\", \"seconds\": 0}},"
                                    + " \"ambienceRange\": 1, \"ambienceRate\": 0}");
            var high =
                    parse(
                            "{\"contact\": {\"top\": {\"type\": \"fire\", \"seconds\": 60}},"
                                    + " \"ambienceRange\": 64, \"ambienceRate\": 10}");

            assertEquals(0.0F, low.contact().get(Side.TOP).seconds());
            assertEquals(Optional.of(0.0F), low.ambienceRate());
            assertEquals(60.0F, high.contact().get(Side.TOP).seconds());
            assertEquals(Optional.of(64.0F), high.ambienceRange());
        }

        @Test
        void parseReadsEffectSecondsAndAmbienceAndWritesThemBack() {
            AnchorSettingsEntity settings =
                    parse(
                            "{\"contact\": {\"top\": {\"type\": \"fire\", \"seconds\": 9}},"
                                    + " \"ambienceRange\": 40, \"ambienceRate\": 0.5}");

            assertEquals(9.0F, settings.contact().get(Side.TOP).seconds());
            assertEquals(Optional.of(40.0F), settings.ambienceRange());
            assertEquals(Optional.of(0.5F), settings.ambienceRate());
            assertEquals(
                    settings,
                    AnchorSettingsParser.saved(
                            AnchorSettingsFormatter.json(settings), problem -> {}));
        }

        @Test
        void parseGivesEachFaceItsUsualSeconds() {
            var faces =
                    parse("{\"contact\": {\"top\": \"lava\", \"north\": \"wither\"}}").contact();

            assertEquals(15.0F, faces.get(Side.TOP).seconds());
            assertEquals(3.0F, faces.get(Side.NORTH).seconds());
        }

        @Test
        void parseRejectsEffectAndAmbienceValuesOutOfBounds() {
            for (String anchor :
                    List.of(
                            "{\"contact\": {\"top\": {\"type\": \"fire\", \"seconds\": 61}}}",
                            "{\"ambienceRange\": 0}",
                            "{\"ambienceRate\": 11}")) {
                assertThrows(IllegalArgumentException.class, () -> parse(anchor), anchor);
            }
        }

        @Test
        void parseReadsEveryFieldAndWritesItBackTheSame() {
            AnchorSettingsEntity settings = parse(EVERYTHING);

            assertEquals(Optional.of("minecraft:oak_log[axis=x]"), settings.block());
            assertEquals(Optional.of(AnchorTool.AXE), settings.tool());
            assertEquals(Optional.of(10.0F), settings.hardness());
            assertEquals(Optional.of(2), settings.sink());
            assertEquals(Optional.of("steadings:camp/spoils"), settings.drops());
            assertEquals(Optional.of(false), settings.flammable());
            assertEquals(Optional.of(true), settings.quicksand());
            assertEquals(
                    new ContactEntity(
                            ContactType.FIRE, 2, ContactEntity.usualSeconds(ContactType.FIRE)),
                    settings.contact().get(Side.TOP));
            assertEquals(EVERYTHING, AnchorSettingsFormatter.json(settings));
            assertEquals(List.of(), problems);
        }

        @Test
        void parseSetsNothingForAnEmptyObject() {
            assertTrue(parse("{}").isEmpty());
            assertEquals("{}", AnchorSettingsFormatter.json(AnchorSettingsEntity.NONE));
        }

        @Test
        void parseAcceptsTheLimits() {
            AnchorSettingsEntity low =
                    parse(
                            "{\"hardness\":-1,\"blastResistance\":0,\"light\":0,\"contact\":{\"all\":{\"damage\":0}},\"sink\":0}");
            AnchorSettingsEntity high =
                    parse(
                            "{\"hardness\":1000,\"blastResistance\":3600000,\"light\":15,\"contact\":{\"all\":{\"damage\":100}},\"sink\":16}");

            assertEquals(Optional.of(-1.0F), low.hardness());
            assertEquals(Optional.of(16), high.sink());
            assertEquals(Optional.of(3_600_000.0F), high.blastResistance());
        }

        @Test
        void parseAcceptsEveryToolAndSeveralBlockProperties() {
            for (AnchorTool tool : AnchorTool.values()) {
                assertEquals(
                        Optional.of(tool),
                        parse("{\"tool\":\"" + tool.name().toLowerCase(Locale.ROOT) + "\"}")
                                .tool());
            }
            String state = "minecraft:oak_stairs[facing=north,half=top]";
            assertEquals(Optional.of(state), parse("{\"block\":\"" + state + "\"}").block());
            assertEquals("{\"light\":7}", AnchorSettingsFormatter.json(parse("{\"light\":7.0}")));
        }

        @ParameterizedTest
        @ValueSource(
                strings = {
                    "null",
                    "{\"light\":15.0000001}",
                    "{\"hardness\":-1.0000001}",
                    "{\"tool\":\"AXE\"}",
                    "{\"block\":null}",
                    "{\"tool\":null}",
                    "{\"light\":\"7\"}",
                    "{\"hardness\":1e40}",
                    "[]",
                    "\"minecraft:stone\"",
                    "{\"block\":\"stone\"}",
                    "{\"block\":\"minecraft:oak_log[axis]\"}",
                    "{\"block\":\"minecraft:oak_log[]\"}",
                    "{\"block\":1}",
                    "{\"hardness\":-0.5}",
                    "{\"hardness\":1001}",
                    "{\"hardness\":\"5\"}",
                    "{\"blastResistance\":-1}",
                    "{\"blastResistance\":3700000}",
                    "{\"tool\":\"sword\"}",
                    "{\"tool\":1}",
                    "{\"tool\":{}}",
                    "{\"light\":16}",
                    "{\"light\":-1}",
                    "{\"light\":1.5}",
                    "{\"soundsLike\":\"wool\"}",
                    "{\"ambientSound\":true}",
                    "{\"particle\":\"End Rod\"}",
                    "{\"contact\":{\"top\":{\"damage\":101}}}",
                    "{\"contact\":{\"top\":{\"damage\":-1}}}",
                    "{\"sink\":17}",
                    "{\"sink\":0.5}",
                    "{\"drops\":\"no_namespace\"}",
                    "{\"drops\":true}",
                    "{\"flammable\":\"no\"}",
                    "{\"quicksand\":1}",
                    "{\"flammable\":null}",
                    "{\"contact\":\"lava\"}",
                    "{\"contact\":{\"top\":\"acid\"}}",
                    "{\"contact\":{\"top\":3}}"
                })
        void parseRefusesAValueThatCannotBeMeant(String json) {
            assertThrows(IllegalArgumentException.class, () -> parse(json));
        }

        @Test
        void parseKeepsTheRestWhenTheBlockIsReplaced() {
            AnchorSettingsEntity settings =
                    parse(EVERYTHING).withBlock("minecraft:oak_log[axis=z]");

            assertEquals(
                    EVERYTHING.replace("axis=x", "axis=z"), AnchorSettingsFormatter.json(settings));
            assertTrue(parse("{\"block\":\"minecraft:stone\"}").withoutBlock().isEmpty());
        }

        @Test
        void parseOnlyReportsAnUnknownField() {
            AnchorSettingsEntity settings = parse("{\"colour\":\"red\",\"light\":3}");

            assertEquals(Optional.of(3), settings.light());
            assertEquals(List.of("anchor: unknown field \"colour\" is ignored"), problems);
        }

        @Test
        void parseNamesContactWhenAReplacedFieldIsWritten() {
            parse("{\"contactDamage\":2,\"contactType\":\"fire\"}");

            assertEquals(2, problems.size());
            for (String said : List.of("\"contact\"", "\"all\"", "\"none\""))
                assertTrue(problems.stream().allMatch(problem -> problem.contains(said)), said);
        }

        @Test
        void parseResultKeepsTheRestWhenWhatTheGameLacksIsDropped() {
            AnchorSettingsEntity settings =
                    parse(EVERYTHING).withoutBlock().withoutSoundsLike().withoutParticle();

            assertEquals(Optional.empty(), settings.block());
            assertEquals(Optional.empty(), settings.soundsLike());
            assertEquals(Optional.empty(), settings.particle());
            assertEquals(Optional.of(7), settings.light());
            assertEquals(Optional.of("minecraft:block.beacon.ambient"), settings.ambientSound());
        }
    }

    @Nested
    @DisplayName("Method saved() behaves correctly")
    class SavedMethod {
        @Test
        void savedReadsSavedTextAndTakesAnythingElseAsAPlainAnchor() {
            assertEquals(
                    EVERYTHING,
                    AnchorSettingsFormatter.json(
                            AnchorSettingsParser.saved(EVERYTHING, problem -> {})));
            assertTrue(AnchorSettingsParser.saved("", problem -> {}).isEmpty());
            assertTrue(AnchorSettingsParser.saved("{", problem -> {}).isEmpty());
            assertTrue(AnchorSettingsParser.saved("[1]", problem -> {}).isEmpty());
            assertTrue(AnchorSettingsParser.saved("null", problem -> {}).isEmpty());
            assertTrue(AnchorSettingsParser.saved("{\"light\":99}", problem -> {}).isEmpty());
        }
    }
}
