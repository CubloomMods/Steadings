package com.steadings.anchor;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnchorInsetTest {
    private static AnchorInset inset(String json, int disguiseSink) {
        return AnchorInset.of(AnchorSettingsParser.parse(JsonParser.parseString(json), problem -> {}), disguiseSink);
    }

    @Test
    void anAnchorIsAFullBlockByDefault() {
        assertEquals(new AnchorInset(0, 0), inset("{}", 0));
        assertEquals(new AnchorInset(0, 0), inset("{\"contactDamage\":0}", 0));
    }

    @Test
    void itSinksAsItsDisguiseDoesUnlessToldOtherwise() {
        assertEquals(new AnchorInset(0, 2), inset("{}", 2));
        assertEquals(new AnchorInset(0, 16), inset("{\"sink\":16}", 2));
        assertEquals(new AnchorInset(0, 0), inset("{\"sink\":0}", 2));
    }

    @Test
    void theExtremesOfBothSettingsCombine() {
        assertEquals(new AnchorInset(1, 16), inset("{\"contactDamage\":100,\"sink\":16}", 0));
        assertEquals(new AnchorInset(0, 0), inset("{\"sink\":0}", 16));
        assertEquals(new AnchorInset(1, 1), inset("{\"contactDamage\":0.01}", 0));
        assertEquals(new AnchorInset(0, 2), inset("{\"contactDamage\":0}", 2));
    }

    @Test
    void aDamagingAnchorCanBeTouchedFromEverySide() {
        assertEquals(new AnchorInset(1, 1), inset("{\"contactDamage\":0.5}", 0));
        assertEquals(new AnchorInset(1, 1), inset("{\"contactDamage\":2,\"sink\":0}", 0));
        assertEquals(new AnchorInset(1, 8), inset("{\"contactDamage\":2,\"sink\":8}", 0));
    }
}
