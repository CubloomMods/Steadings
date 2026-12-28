package com.steadings.features.reaction.domain.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.steadings.core.constants.Enums.Audience;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SayActionEntityTest {
    private static Optional<String> line(Audience to, String text, Optional<String> player) {
        return new SayActionEntity(Optional.empty(), text, to).line(player, "Old Tower");
    }

    @Nested
    @DisplayName("Method line() behaves correctly")
    class LineMethod {
        private static final String TEXT = "{player} destroyed {landmark}!";

        @Test
        void lineFillsThePlayerAndTheLandmarkForEveryone() {
            assertEquals(
                    Optional.of("Alex destroyed Old Tower!"),
                    line(Audience.ALL, TEXT, Optional.of("Alex")));
        }

        @Test
        void lineFillsThePlayerAndTheLandmarkForThePlayer() {
            assertEquals(
                    Optional.of("Alex destroyed Old Tower!"),
                    line(Audience.PLAYER, TEXT, Optional.of("Alex")));
        }

        @Test
        void lineSaysNothingToEveryoneThatNamesAnUnknownPlayer() {
            assertEquals(Optional.empty(), line(Audience.ALL, TEXT, Optional.empty()));
        }

        @Test
        void lineTellsEveryoneWhatNeedsNoPlayer() {
            assertEquals(
                    Optional.of("Old Tower has fallen."),
                    line(Audience.ALL, "{landmark} has fallen.", Optional.empty()));
        }

        @Test
        void lineSaysNothingToAPlayerWhoIsNotKnown() {
            assertEquals(
                    Optional.empty(),
                    line(Audience.PLAYER, "{landmark} has fallen.", Optional.empty()));
        }

        @Test
        void lineKeepsBracesThatAreNoPlaceholder() {
            assertEquals(
                    Optional.of("{gold} {x}"), line(Audience.ALL, "{gold} {x}", Optional.empty()));
        }
    }
}
