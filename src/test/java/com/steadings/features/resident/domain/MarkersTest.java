package com.steadings.features.resident.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class MarkersTest {
    @Test
    void aSteadingsMarkerNamesItsSlot() {
        assertEquals(Optional.of("trainer"), Markers.slotOf("steadings:trainer"));
        assertEquals(Optional.of("wine_seller_2"), Markers.slotOf("steadings:wine_seller_2"));
    }

    @Test
    void otherMetadataIsNotOurs() {
        assertEquals(Optional.empty(), Markers.slotOf("other:trainer"));
        assertEquals(Optional.empty(), Markers.slotOf("trainer"));
        assertEquals(Optional.empty(), Markers.slotOf(""));
        assertEquals(Optional.empty(), Markers.slotOf(null));
    }

    @Test
    void anEmptyOrBadSlotNameIsRefused() {
        assertEquals(Optional.empty(), Markers.slotOf("steadings:"));
        assertEquals(Optional.empty(), Markers.slotOf("steadings:Trainer"));
        assertEquals(Optional.empty(), Markers.slotOf("steadings:a b"));
    }

    @Test
    void slotNamesAreLowerCaseWordsOnly() {
        assertTrue(Markers.validSlot("a_1"));
        assertFalse(Markers.validSlot("A"));
        assertFalse(Markers.validSlot(""));
        assertFalse(Markers.validSlot(null));
    }

    @Test
    void theMarkerIsCaseSensitiveAndTakesOneWord() {
        assertEquals(Optional.empty(), Markers.slotOf("STEADINGS:trainer"));
        assertEquals(Optional.empty(), Markers.slotOf("steadings:trainer:x"));
    }
}
