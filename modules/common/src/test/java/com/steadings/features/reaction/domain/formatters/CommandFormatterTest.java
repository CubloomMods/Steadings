package com.steadings.features.reaction.domain.formatters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CommandFormatterTest {

    @Nested
    @DisplayName("Method fill() behaves correctly")
    class FillMethod {
        @Test
        void fillPutsTheLandmarksNameIn() {
            assertEquals(
                    "say Old Tower fell",
                    CommandFormatter.fill("say {landmark} fell", Map.of("landmark", "Old Tower")));
        }

        @Test
        void fillReplacesPlaceholdersOnceAndKeepsOtherBraces() {
            String filled =
                    CommandFormatter.fill(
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
            assertTrue(CommandFormatter.needsPlayer("say {uuid}"));
            assertFalse(CommandFormatter.namesPlayer("say {uuid}"));
            assertFalse(CommandFormatter.needsPlayer("say {x}"));
        }
    }

    @Nested
    @DisplayName("Method safeName() behaves correctly")
    class SafeNameMethod {
        @Test
        void safeNameRefusesANameThatCouldChangeTheCommand() {
            assertTrue(CommandFormatter.safeName("Some_One1"));
            assertFalse(CommandFormatter.safeName("@a"));
            assertFalse(CommandFormatter.safeName("a b"));
            assertFalse(CommandFormatter.safeName(".bedrock"));
            assertFalse(CommandFormatter.safeName("abcdefghijklmnopq"));
        }
    }
}
