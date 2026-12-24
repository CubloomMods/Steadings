package com.steadings.anchor;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnchorSettingsTest {
    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"block\":\"minecraft:sand\"}", "{\"drops\":\"a:b\"}", "{\"contactDamage\":0}",
            "{\"contactType\":\"wither\"}", "{\"quicksand\":false}"})
    void whatTheBlockAnswersItselfIsNotAskedByPosition(String json) {
        assertFalse(AnchorSettingsParser.saved(json).asksByPosition());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"quicksand\":true}", "{\"hardness\":1}", "{\"blastResistance\":1}", "{\"tool\":\"axe\"}", "{\"light\":0}",
            "{\"soundsLike\":\"a:b\"}", "{\"ambientSound\":\"a:b\"}", "{\"particle\":\"a:b\"}", "{\"sink\":0}", "{\"flammable\":false}",
            "{\"contactDamage\":1}"})
    void eachOfTheseIsAskedByPosition(String json) {
        assertTrue(AnchorSettingsParser.saved(json).asksByPosition());
    }

    @Test
    void contactDamagePricksUnlessAnotherWayIsWritten() {
        assertEquals(ContactType.PRICK, AnchorSettings.NONE.contact());
        assertEquals(ContactType.FIRE, AnchorSettingsParser.saved("{\"contactType\":\"fire\"}").contact());
    }

    @Test
    void onlyAWrittenTrueMakesQuicksand() {
        assertFalse(AnchorSettings.NONE.isQuicksand());
        assertFalse(AnchorSettingsParser.saved("{\"quicksand\":false}").isQuicksand());
        assertTrue(AnchorSettingsParser.saved("{\"quicksand\":true}").isQuicksand());
    }

    @ParameterizedTest
    @CsvSource({"'{}', 0, 0", "'{}', 60, 60", "'{\"flammable\":false}', 60, 0", "'{\"flammable\":true}', 60, 60",
            "'{\"flammable\":true}', 0, 20"})
    void fireFollowsTheBlockUnlessTheLandmarkSaysOtherwise(String json, int own, int expected) {
        assertEquals(expected, AnchorSettingsParser.saved(json).fire(own, AnchorSettings.PLANK_FLAMMABILITY));
    }
}
