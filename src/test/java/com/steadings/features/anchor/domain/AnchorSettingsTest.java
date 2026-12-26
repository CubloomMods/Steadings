package com.steadings.features.anchor.domain;

import static com.steadings.core.constants.Constants.Anchor.PLANK_FLAMMABILITY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.core.constants.Enums.ContactType;
import com.steadings.core.constants.Enums.Side;
import com.steadings.features.anchor.data.AnchorSettingsParser;
import com.steadings.features.anchor.data.AnchorSettingsWriter;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class AnchorSettingsTest {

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
            Map<Side, Contact> faces =
                    AnchorSettingsParser.saved(
                                    "{\"contact\":{\"all\":\"prick\",\"sides\":\"wither\",\"north\":{\"type\":\"fire\",\"damage\":2}}}",
                                    problem -> {})
                            .contact();

            assertEquals(
                    new Contact(ContactType.FIRE, 2, Contact.usualSeconds(ContactType.FIRE)),
                    faces.get(Side.NORTH));
            assertEquals(
                    new Contact(ContactType.WITHER, 1, Contact.usualSeconds(ContactType.WITHER)),
                    faces.get(Side.EAST));
            assertEquals(
                    new Contact(ContactType.PRICK, 1, Contact.usualSeconds(ContactType.PRICK)),
                    faces.get(Side.TOP));
            assertEquals(
                    new Contact(ContactType.PRICK, 1, Contact.usualSeconds(ContactType.PRICK)),
                    faces.get(Side.BOTTOM));
        }

        @Test
        void contactDoesNothingForAnUncoveredSideAndGivesATypeItsDamage() {
            Map<Side, Contact> faces =
                    AnchorSettingsParser.saved(
                                    "{\"contact\":{\"top\":\"lava\",\"west\":{\"damage\":3}}}",
                                    problem -> {})
                            .contact();

            assertEquals(
                    Map.of(
                            Side.TOP,
                            new Contact(
                                    ContactType.LAVA, 4, Contact.usualSeconds(ContactType.LAVA)),
                            Side.WEST,
                            new Contact(
                                    ContactType.PRICK, 3, Contact.usualSeconds(ContactType.PRICK))),
                    faces);
        }
    }

    @Nested
    @DisplayName("Method turned() behaves correctly")
    class TurnedMethod {
        @Test
        void turnedKeepsWhatIsWrittenAndTurnsItWithTheBuilding() {
            AnchorSettings settings =
                    AnchorSettingsParser.saved(
                            "{\"contact\":{\"north\":\"fire\",\"top\":\"magma\"}}", problem -> {});

            assertEquals(
                    settings,
                    AnchorSettingsParser.saved(AnchorSettingsWriter.json(settings), problem -> {}));
            assertEquals(
                    Map.of(
                            Side.EAST,
                            new Contact(
                                    ContactType.FIRE, 1, Contact.usualSeconds(ContactType.FIRE)),
                            Side.TOP,
                            new Contact(
                                    ContactType.MAGMA, 1, Contact.usualSeconds(ContactType.MAGMA))),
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
            assertFalse(AnchorSettings.NONE.isQuicksand());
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
