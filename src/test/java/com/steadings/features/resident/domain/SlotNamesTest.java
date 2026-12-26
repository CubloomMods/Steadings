package com.steadings.features.resident.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SlotNamesTest {

    @Nested
    @DisplayName("Method validSlot() behaves correctly")
    class ValidSlotMethod {
        @Test
        void validSlotAcceptsLowerCaseWordsOnly() {
            assertTrue(SlotNames.validSlot("a_1"));
            for (String name : new String[] {null, "", "A", "a b", "a:b"})
                assertFalse(SlotNames.validSlot(name), name);
        }
    }
}
