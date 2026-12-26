package com.steadings.features.loot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class LootNamesTest {

    @Nested
    @DisplayName("Method validName() behaves correctly")
    class ValidNameMethod {
        @Test
        void validNameAcceptsLowerCaseLettersDigitsAndUnderscores() {
            assertTrue(LootNames.validName("rare_2"));
            for (String name : new String[] {null, "", "Rare", "a b", "a-b", "a:b"})
                assertFalse(LootNames.validName(name), name);
        }
    }
}
