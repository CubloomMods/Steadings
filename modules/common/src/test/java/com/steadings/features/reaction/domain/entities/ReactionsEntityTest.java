package com.steadings.features.reaction.domain.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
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

    @Nested
    @DisplayName("Method title() behaves correctly")
    class TitleMethod {
        @Test
        void titleGivesTheNameOfTheLandmark() {
            ReactionsEntity named =
                    new ReactionsEntity(
                            List.of(),
                            List.of(),
                            List.of(),
                            "{}",
                            LimitsEntity.USUAL,
                            Optional.of("Old Tower"));

            assertEquals("Old Tower", named.title("steadings:watchtower"));
        }

        @Test
        void titleGivesTheFileNameOfALandmarkWithoutOne() {
            assertEquals("watchtower", ReactionsEntity.NONE.title("steadings:watchtower"));
        }
    }
}
