package com.steadings.features.reaction.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CommandTextTest {

    @Nested
    @DisplayName("Method fill() behaves correctly")
    class FillMethod {
        @Test
        void fillReplacesPlaceholdersOnceAndKeepsOtherBraces() {
            String filled =
                    CommandText.fill(
                            "give {player} stick[custom_data={a:1}] {x} {other}",
                            Map.of("player", "{x}", "x", "5"));

            assertEquals("give {x} stick[custom_data={a:1}] 5 {other}", filled);
        }
    }

    @Nested
    @DisplayName("Method needsPlayer() behaves correctly")
    class NeedsPlayerMethod {
        @Test
        void needsPlayerIsTrueOnlyForPlayerAndUuid() {
            assertTrue(CommandText.needsPlayer("say {uuid}"));
            assertFalse(CommandText.namesPlayer("say {uuid}"));
            assertFalse(CommandText.needsPlayer("say {x}"));
        }
    }

    @Nested
    @DisplayName("Method safeName() behaves correctly")
    class SafeNameMethod {
        @Test
        void safeNameRefusesANameThatCouldChangeTheCommand() {
            assertTrue(CommandText.safeName("Some_One1"));
            assertFalse(CommandText.safeName("@a"));
            assertFalse(CommandText.safeName("a b"));
            assertFalse(CommandText.safeName(".bedrock"));
            assertFalse(CommandText.safeName("abcdefghijklmnopq"));
        }
    }
}
