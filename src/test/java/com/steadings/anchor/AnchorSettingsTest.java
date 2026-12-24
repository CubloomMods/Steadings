package com.steadings.anchor;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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
