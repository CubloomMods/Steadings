package com.steadings.features.landmark.domain.entities;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.core.constants.Enums.KeepOut;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class KeptBoxEntityTest {
    // Ores kept two blocks away from a box from 0 to 9 on every side.
    private static final KeptBoxEntity KEPT =
            new KeptBoxEntity(
                    new BlockAreaEntity(0, 0, 0, 9, 9, 9),
                    new KeepOutEntity(Set.of(KeepOut.ORES), Optional.of(2)));

    @Nested
    @DisplayName("Method refuses() behaves correctly")
    class RefusesMethod {
        @Test
        void refusesWhatIsKeptOutUpToTheMargin() {
            assertTrue(KEPT.refuses(BlockAreaEntity.block(5, 5, 5), KeepOut.ORES));
            assertTrue(KEPT.refuses(BlockAreaEntity.block(11, 5, 5), KeepOut.ORES));
            assertFalse(KEPT.refuses(BlockAreaEntity.block(12, 5, 5), KeepOut.ORES));
        }

        @Test
        void refusesNothingOfAKindTheLandmarkLetsIn() {
            assertFalse(KEPT.refuses(BlockAreaEntity.block(5, 5, 5), KeepOut.SPRINGS));
        }
    }
}
