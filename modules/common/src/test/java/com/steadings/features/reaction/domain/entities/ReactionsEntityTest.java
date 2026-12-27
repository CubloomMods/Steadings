package com.steadings.features.reaction.domain.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ReactionsEntityTest {
    @Nested
    @DisplayName("Method unreadable() behaves correctly")
    class UnreadableMethod {
        @Test
        void unreadableKeepsTheTextWithoutRules() {
            ReactionsEntity kept = ReactionsEntity.unreadable("{\"healed\": []}");

            assertTrue(kept.isEmpty());
            assertEquals("{\"healed\": []}", kept.source());
        }
    }
}
