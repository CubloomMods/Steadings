package com.steadings.features.anchor.domain.entities;

import static com.steadings.core.constants.Constants.Anchor.PLANK_FLAMMABILITY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.core.constants.Enums.ContactType;
import com.steadings.core.constants.Enums.Side;
import com.steadings.features.anchor.data.formatters.AnchorSettingsFormatter;
import com.steadings.features.anchor.data.parsers.AnchorSettingsParser;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class AnchorSettingsEntityTest {

    @Nested
    @DisplayName("Method asksByPosition() behaves correctly")
    class AsksByPositionMethod {
        @ParameterizedTest
        @ValueSource(
                strings = {
                    "{}",
                    "{\"block\":\"minecraft:sand\"}",
                    "{\"drops\":\"a:b\"}",
                    "{\"contact\":{\"top\":\"none\"}}",
                    "{\"contact\":{\"all\":{\"damage\":0}}}",
                    "{\"quicksand\":false}"
                })
        void asksByPositionSaysNoForWhatTheBlockAnswersItself(String json) {
            assertFalse(AnchorSettingsParser.saved(json, problem -> {}).asksByPosition());
        }

        @ParameterizedTest
        @ValueSource(
                strings = {
                    "{\"quicksand\":true}",
                    "{\"hardness\":1}",
                    "{\"blastResistance\":1}",
                    "{\"tool\":\"axe\"}",
                    "{\"light\":0}",
                    "{\"soundsLike\":\"a:b\"}",
                    "{\"ambientSound\":\"a:b\"}",
                    "{\"particle\":\"a:b\"}",
                    "{\"sink\":0}",
                    "{\"flammable\":false}",
                    "{\"contact\":{\"north\":\"fire\"}}"
                })
        void asksByPositionSaysYesForEachWrittenSetting(String json) {
            assertTrue(AnchorSettingsParser.saved(json, problem -> {}).asksByPosition());
        }
    }

    @Nested
    @DisplayName("Method contact() behaves correctly")
    class ContactMethod {
        @Test
        void contactPrefersANamedSideOverSidesOverAll() {
            Map<Side, ContactEntity> faces =
                    AnchorSettingsParser.saved(
                                    "{\"contact\":{\"all\":\"prick\",\"sides\":\"wither\",\"north\":{\"type\":\"fire\",\"damage\":2}}}",
                                    problem -> {})
                            .contact();

            assertEquals(
                    new ContactEntity(
                            ContactType.FIRE, 2, ContactEntity.usualSeconds(ContactType.FIRE)),
                    faces.get(Side.NORTH));
            assertEquals(
                    new ContactEntity(
                            ContactType.WITHER, 1, ContactEntity.usualSeconds(ContactType.WITHER)),
                    faces.get(Side.EAST));
            assertEquals(
                    new ContactEntity(
                            ContactType.PRICK, 1, ContactEntity.usualSeconds(ContactType.PRICK)),
                    faces.get(Side.TOP));
            assertEquals(
                    new ContactEntity(
                            ContactType.PRICK, 1, ContactEntity.usualSeconds(ContactType.PRICK)),
                    faces.get(Side.BOTTOM));
        }

        @Test
        void contactDoesNothingForAnUncoveredSideAndGivesATypeItsDamage() {
            Map<Side, ContactEntity> faces =
                    AnchorSettingsParser.saved(
                                    "{\"contact\":{\"top\":\"lava\",\"west\":{\"damage\":3}}}",
                                    problem -> {})
                            .contact();

            assertEquals(
                    Map.of(
                            Side.TOP,
                            new ContactEntity(
                                    ContactType.LAVA,
                                    4,
                                    ContactEntity.usualSeconds(ContactType.LAVA)),
                            Side.WEST,
                            new ContactEntity(
                                    ContactType.PRICK,
                                    3,
                                    ContactEntity.usualSeconds(ContactType.PRICK))),
                    faces);
        }
    }

    @Nested
    @DisplayName("Method turned() behaves correctly")
    class TurnedMethod {
        @Test
        void turnedKeepsWhatIsWrittenAndTurnsItWithTheBuilding() {
            AnchorSettingsEntity settings =
                    AnchorSettingsParser.saved(
                            "{\"contact\":{\"north\":\"fire\",\"top\":\"magma\"}}", problem -> {});

            assertEquals(
                    settings,
                    AnchorSettingsParser.saved(
                            AnchorSettingsFormatter.json(settings), problem -> {}));
            assertEquals(
                    Map.of(
                            Side.EAST,
                            new ContactEntity(
                                    ContactType.FIRE,
                                    1,
                                    ContactEntity.usualSeconds(ContactType.FIRE)),
                            Side.TOP,
                            new ContactEntity(
                                    ContactType.MAGMA,
                                    1,
                                    ContactEntity.usualSeconds(ContactType.MAGMA))),
                    settings.turned(1).contact());
        }
    }

    @Nested
    @DisplayName("Method replacesBurn() behaves correctly")
    class ReplacesBurnMethod {
        @ParameterizedTest
        @CsvSource({
            "'{}', false",
            "'{\"contact\":{\"sides\":\"lava\"}}', false",
            "'{\"contact\":{\"top\":\"magma\"}}', false",
            "'{\"contact\":{\"top\":\"none\"}}', true",
            "'{\"contact\":{\"all\":\"wither\"}}', true"
        })
        void replacesBurnIsTrueOnlyForSomethingElseOnTop(String json, boolean replaces) {
            assertEquals(replaces, AnchorSettingsParser.saved(json, problem -> {}).replacesBurn());
        }
    }

    @Nested
    @DisplayName("Method isQuicksand() behaves correctly")
    class IsQuicksandMethod {
        @Test
        void isQuicksandIsTrueOnlyForAWrittenTrue() {
            assertFalse(AnchorSettingsEntity.NONE.isQuicksand());
            assertFalse(
                    AnchorSettingsParser.saved("{\"quicksand\":false}", problem -> {})
                            .isQuicksand());
            assertTrue(
                    AnchorSettingsParser.saved("{\"quicksand\":true}", problem -> {})
                            .isQuicksand());
        }
    }

    @Nested
    @DisplayName("Method fire() behaves correctly")
    class FireMethod {
        @ParameterizedTest
        @CsvSource({
            "'{}', 0, 0",
            "'{}', 60, 60",
            "'{\"flammable\":false}', 60, 0",
            "'{\"flammable\":true}', 60, 60",
            "'{\"flammable\":true}', 0, 20"
        })
        void fireFollowsTheBlockUnlessTheLandmarkSaysOtherwise(String json, int own, int expected) {
            assertEquals(
                    expected,
                    AnchorSettingsParser.saved(json, problem -> {}).fire(own, PLANK_FLAMMABILITY));
        }
    }
}
