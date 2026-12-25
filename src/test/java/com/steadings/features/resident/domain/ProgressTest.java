package com.steadings.features.resident.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ProgressTest {
    @Nested
    @DisplayName("Method stuck() behaves correctly")
    class StuckMethod {
        @Test
        void stuckIsTrueOnlyWhenAWholeWindowPassesWithoutMovement() {
            Progress progress = new Progress(3, 1);

            assertFalse(progress.stuck(0, 0, 0));
            assertFalse(progress.stuck(0, 0, 0));
            assertFalse(progress.stuck(0, 0, 0));
            assertTrue(progress.stuck(0.5, 0, 0));
        }

        @Test
        void stuckIsFalseWhenItMovedFarEnough() {
            Progress progress = new Progress(2, 1);
            progress.stuck(0, 0, 0);
            progress.stuck(0, 0, 0);

            assertFalse(progress.stuck(0, 0, 1));
        }
    }

    @Nested
    @DisplayName("Method reset() behaves correctly")
    class ResetMethod {
        @Test
        void resetStartsANewWindow() {
            Progress progress = new Progress(1, 1);
            progress.stuck(0, 0, 0);

            progress.reset();

            assertFalse(progress.stuck(0, 0, 0));
            assertTrue(progress.stuck(0, 0, 0));
        }
    }
}
