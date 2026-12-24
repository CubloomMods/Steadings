package com.steadings.anchor;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnchorSettingsTest {
    @Test
    void aBurningDisguiseBurnsWithoutAWrittenContactDamage() {
        assertEquals(AnchorHazard.BURN, AnchorSettings.NONE.hazard(true));
        assertEquals(AnchorHazard.NONE, AnchorSettings.NONE.hazard(false));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void aWrittenContactDamageTakesThePlaceOfTheBurn(boolean burningDisguise) {
        assertEquals(AnchorHazard.CONTACT, AnchorSettingsParser.saved("{\"contactDamage\":2}").hazard(burningDisguise));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void aContactDamageOfZeroTakesAwayAllHurt(boolean burningDisguise) {
        assertEquals(AnchorHazard.NONE, AnchorSettingsParser.saved("{\"contactDamage\":0}").hazard(burningDisguise));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 5, 60})
    void fireFollowsTheDisguiseWithoutASetting(int disguise) {
        assertEquals(disguise, AnchorSettings.NONE.fire(disguise, 20));
    }

    @Test
    void aRealBlocksOwnNumberStandsUnlessTheLandmarkSaysOtherwise() {
        assertEquals(5, AnchorSettings.fire(Optional.empty(), 5, 20));
        assertEquals(0, AnchorSettings.fire(Optional.of(false), 5, 20));
        assertEquals(5, AnchorSettings.fire(Optional.of(true), 5, 20));
        assertEquals(20, AnchorSettings.fire(Optional.of(true), 0, 20));
    }

    @Test
    void flammableFalseKeepsFireOffABurningDisguise() {
        assertEquals(0, AnchorSettingsParser.saved("{\"flammable\":false}").fire(60, 20));
    }

    @Test
    void flammableTrueKeepsTheDisguisesNumberAndGivesOneToADisguiseWithout() {
        AnchorSettings burns = AnchorSettingsParser.saved("{\"flammable\":true}");

        assertEquals(60, burns.fire(60, 20));
        assertEquals(20, burns.fire(0, 20));
    }

    @Test
    void onlyAWrittenTrueMakesQuicksand() {
        assertFalse(AnchorSettings.NONE.isQuicksand());
        assertFalse(AnchorSettingsParser.saved("{\"quicksand\":false}").isQuicksand());
        assertTrue(AnchorSettingsParser.saved("{\"quicksand\":true}").isQuicksand());
    }

    @Test
    void aRealBlockIsOnlyAskedAboutWhatWasWrittenForItByPosition() {
        AnchorSettings plain = AnchorSettingsParser.saved(
                "{\"block\":\"minecraft:sand\",\"real\":true,\"drops\":\"a:b\",\"contactDamage\":1,\"contactType\":\"wither\"}");

        assertTrue(plain.isReal());
        assertFalse(plain.asksOfARealBlock());
        assertFalse(plain.asCopy().isReal());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"quicksand\":true}", "{\"hardness\":1}", "{\"blastResistance\":1}", "{\"tool\":\"axe\"}", "{\"light\":0}",
            "{\"soundsLike\":\"a:b\"}", "{\"ambientSound\":\"a:b\"}", "{\"particle\":\"a:b\"}", "{\"sink\":0}", "{\"flammable\":false}"})
    void eachOfTheseIsAskedByPosition(String json) {
        assertTrue(AnchorSettingsParser.saved(json).asksOfARealBlock());
    }

    @Test
    void contactDamagePricksUnlessAnotherWayIsWritten() {
        assertEquals(ContactType.PRICK, AnchorSettings.NONE.contact());
        assertEquals(ContactType.FIRE, AnchorSettingsParser.saved("{\"contactType\":\"fire\"}").contact());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"block\":\"minecraft:crying_obsidian\"}", "{\"light\":3,\"soundsLike\":\"minecraft:stone\"}"})
    void theDisguisesAmbienceStaysWhenNoneIsWritten(String json) {
        assertTrue(AnchorSettingsParser.saved(json).keepsOwnAmbience());
    }

    @Test
    void anAnchorWithoutSettingsKeepsItToo() {
        assertTrue(AnchorSettings.NONE.keepsOwnAmbience());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"particle\":\"minecraft:end_rod\"}", "{\"ambientSound\":\"minecraft:block.beacon.ambient\"}",
            "{\"particle\":\"minecraft:end_rod\",\"ambientSound\":\"minecraft:block.beacon.ambient\"}"})
    void aWrittenParticleOrSoundReplacesTheDisguisesAmbience(String json) {
        assertFalse(AnchorSettingsParser.saved(json).keepsOwnAmbience());
    }
}
