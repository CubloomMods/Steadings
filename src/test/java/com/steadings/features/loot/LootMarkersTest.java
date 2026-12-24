package com.steadings.features.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LootMarkersTest {
    @Test
    void bothWaysMinecraftSavesAPlainNameAreRead() {
        assertEquals(Optional.of("supplies"), LootMarkers.marked("\"steadings:supplies\""));
        assertEquals(
                Optional.of("supplies"), LootMarkers.marked("{\"text\":\"steadings:supplies\"}"));
        assertEquals(
                Optional.of("supplies"),
                LootMarkers.marked("{\"italic\":false,\"text\":\"steadings:supplies\"}"));
    }

    @Test
    void anyOtherNameIsNoMarker() {
        for (String name :
                List.of(
                        "\"Supplies\"",
                        "\"minecraft:supplies\"",
                        "{\"translate\":\"steadings:supplies\"}",
                        "{\"text\":\"steadings:\",\"extra\":[\"supplies\"]}",
                        "[\"steadings:supplies\"]",
                        "{\"text\":",
                        "",
                        "null")) {
            assertEquals(Optional.empty(), LootMarkers.marked(name), name);
        }
    }

    @Test
    void aMistypedMarkerIsStillReturnedSoItCanBeReported() {
        assertEquals(Optional.of("Supplies"), LootMarkers.marked("\"steadings:Supplies\""));
        assertEquals(Optional.of(""), LootMarkers.marked("\"steadings:\""));
    }

    @Test
    void namesUseLowerCaseLettersDigitsAndUnderscores() {
        assertTrue(LootMarkers.validName("rare_2"));
        for (String name : new String[] {null, "", "Rare", "a b", "a-b", "a:b"})
            assertFalse(LootMarkers.validName(name), name);
    }
}
