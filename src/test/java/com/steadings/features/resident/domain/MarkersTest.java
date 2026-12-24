package com.steadings.features.resident.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class MarkersTest {

    @Nested
    @DisplayName("Method slotOf() behaves correctly")
    class SlotOfMethod {
        @Test
        void slotOfReadsTheSlotFromASteadingsMarker() {
            assertEquals(Optional.of("trainer"), Markers.slotOf("steadings:trainer"));
            assertEquals(Optional.of("wine_seller_2"), Markers.slotOf("steadings:wine_seller_2"));
        }

        @Test
        void slotOfIgnoresOtherMetadata() {
            assertEquals(Optional.empty(), Markers.slotOf("other:trainer"));
            assertEquals(Optional.empty(), Markers.slotOf("trainer"));
            assertEquals(Optional.empty(), Markers.slotOf(""));
            assertEquals(Optional.empty(), Markers.slotOf(null));
        }

        @Test
        void slotOfRefusesAnEmptyOrBadName() {
            assertEquals(Optional.empty(), Markers.slotOf("steadings:"));
            assertEquals(Optional.empty(), Markers.slotOf("steadings:Trainer"));
            assertEquals(Optional.empty(), Markers.slotOf("steadings:a b"));
        }

        @Test
        void slotOfIsCaseSensitiveAndTakesOneWord() {
            assertEquals(Optional.empty(), Markers.slotOf("STEADINGS:trainer"));
            assertEquals(Optional.empty(), Markers.slotOf("steadings:trainer:x"));
        }
    }

    @Nested
    @DisplayName("Method validSlot() behaves correctly")
    class ValidSlotMethod {
        @Test
        void validSlotAcceptsLowerCaseWordsOnly() {
            assertTrue(Markers.validSlot("a_1"));
            assertFalse(Markers.validSlot("A"));
            assertFalse(Markers.validSlot(""));
            assertFalse(Markers.validSlot(null));
        }
    }
}
