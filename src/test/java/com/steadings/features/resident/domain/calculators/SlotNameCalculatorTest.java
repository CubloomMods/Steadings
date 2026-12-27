package com.steadings.features.resident.domain.calculators;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SlotNameCalculatorTest {

    @Nested
    @DisplayName("Method validSlot() behaves correctly")
    class ValidSlotMethod {
        @Test
        void validSlotAcceptsLowerCaseWordsOnly() {
            assertTrue(SlotNameCalculator.validSlot("a_1"));
            for (String name : new String[] {null, "", "A", "a b", "a:b"})
                assertFalse(SlotNameCalculator.validSlot(name), name);
        }
    }
}
