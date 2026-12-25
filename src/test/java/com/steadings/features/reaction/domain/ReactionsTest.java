package com.steadings.features.reaction.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ReactionsTest {
    @Nested
    @DisplayName("Method unreadable() behaves correctly")
    class UnreadableMethod {
        @Test
        void unreadableKeepsTheTextWithoutRules() {
            Reactions kept = Reactions.unreadable("{\"healed\": []}");

            assertTrue(kept.isEmpty());
            assertEquals("{\"healed\": []}", kept.source());
        }
    }
}
