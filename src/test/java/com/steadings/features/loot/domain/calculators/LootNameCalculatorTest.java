package com.steadings.features.loot.domain.calculators;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class LootNameCalculatorTest {

    @Nested
    @DisplayName("Method validName() behaves correctly")
    class ValidNameMethod {
        @Test
        void validNameAcceptsLowerCaseLettersDigitsAndUnderscores() {
            assertTrue(LootNameCalculator.validName("rare_2"));
            for (String name : new String[] {null, "", "Rare", "a b", "a-b", "a:b"})
                assertFalse(LootNameCalculator.validName(name), name);
        }
    }
}
