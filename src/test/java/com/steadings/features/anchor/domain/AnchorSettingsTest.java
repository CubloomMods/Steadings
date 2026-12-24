package com.steadings.features.anchor.domain;

import static com.steadings.core.constants.AnchorConstants.PLANK_FLAMMABILITY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.core.constants.ContactType;
import com.steadings.core.constants.Side;
import com.steadings.features.anchor.data.AnchorSettingsParser;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class AnchorSettingsTest {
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
    void whatTheBlockAnswersItselfIsNotAskedByPosition(String json) {
        assertFalse(AnchorSettingsParser.saved(json).asksByPosition());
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
    void eachOfTheseIsAskedByPosition(String json) {
        assertTrue(AnchorSettingsParser.saved(json).asksByPosition());
    }

    @Test
    void aNamedSideBeatsSidesWhichBeatsAll() {
        Map<Side, Contact> faces =
                AnchorSettingsParser.saved(
                                "{\"contact\":{\"all\":\"prick\",\"sides\":\"wither\",\"north\":{\"type\":\"fire\",\"damage\":2}}}")
                        .contact();

        assertEquals(new Contact(ContactType.FIRE, 2), faces.get(Side.NORTH));
        assertEquals(new Contact(ContactType.WITHER, 1), faces.get(Side.EAST));
        assertEquals(new Contact(ContactType.PRICK, 1), faces.get(Side.TOP));
        assertEquals(new Contact(ContactType.PRICK, 1), faces.get(Side.BOTTOM));
    }

    @Test
    void aSideNothingCoversDoesNothingAndATypeHasItsOwnDamage() {
        Map<Side, Contact> faces =
                AnchorSettingsParser.saved(
                                "{\"contact\":{\"top\":\"lava\",\"west\":{\"damage\":3}}}")
                        .contact();

        assertEquals(
                Map.of(
                        Side.TOP,
                        new Contact(ContactType.LAVA, 4),
                        Side.WEST,
                        new Contact(ContactType.PRICK, 3)),
                faces);
    }

    @Test
    void whatIsReadIsWrittenBackTheSameAndTurnsWithTheBuilding() {
        AnchorSettings settings =
                AnchorSettingsParser.saved("{\"contact\":{\"north\":\"fire\",\"top\":\"magma\"}}");

        assertEquals(settings, AnchorSettingsParser.saved(settings.json()));
        assertEquals(
                Map.of(
                        Side.EAST,
                        new Contact(ContactType.FIRE, 1),
                        Side.TOP,
                        new Contact(ContactType.MAGMA, 1)),
                settings.turned(1).contact());
    }

    @ParameterizedTest
    @CsvSource({
        "'{}', false",
        "'{\"contact\":{\"sides\":\"lava\"}}', false",
        "'{\"contact\":{\"top\":\"magma\"}}', false",
        "'{\"contact\":{\"top\":\"none\"}}', true",
        "'{\"contact\":{\"all\":\"wither\"}}', true"
    })
    void onlySomethingElseOnTopTakesTheMagmaBurnAway(String json, boolean replaces) {
        assertEquals(replaces, AnchorSettingsParser.saved(json).replacesBurn());
    }

    @Test
    void onlyAWrittenTrueMakesQuicksand() {
        assertFalse(AnchorSettings.NONE.isQuicksand());
        assertFalse(AnchorSettingsParser.saved("{\"quicksand\":false}").isQuicksand());
        assertTrue(AnchorSettingsParser.saved("{\"quicksand\":true}").isQuicksand());
    }

    @ParameterizedTest
    @CsvSource({
        "'{}', 0, 0",
        "'{}', 60, 60",
        "'{\"flammable\":false}', 60, 0",
        "'{\"flammable\":true}', 60, 60",
        "'{\"flammable\":true}', 0, 20"
    })
    void fireFollowsTheBlockUnlessTheLandmarkSaysOtherwise(String json, int own, int expected) {
        assertEquals(expected, AnchorSettingsParser.saved(json).fire(own, PLANK_FLAMMABILITY));
    }
}
