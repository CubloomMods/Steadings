package com.steadings.features.landmark.domain.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.shared.domain.entities.PointEntity;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PositionsEntityTest {
    private static final PointEntity SIZE = new PointEntity(3, 4, 5);

    private static PositionsEntity anchored(PointEntity anchor) {
        return new PositionsEntity(Map.of(), Map.of(), Optional.of(anchor));
    }

    @Nested
    @DisplayName("Method problem() behaves correctly")
    class ProblemMethod {
        @Test
        void problemIsEmptyForPositionsInsideTheSize() {
            var positions =
                    new PositionsEntity(
                            Map.of("guard", List.of(new PointEntity(2, 3, 4))),
                            Map.of("box", List.of(new PointEntity(0, 0, 0))),
                            Optional.empty());

            assertEquals(Optional.empty(), positions.problem(SIZE, Set.of()));
        }

        @Test
        void problemNamesAPositionOutsideTheSize() {
            var positions =
                    new PositionsEntity(
                            Map.of(),
                            Map.of("box", List.of(new PointEntity(3, 0, 0))),
                            Optional.empty());

            assertTrue(positions.problem(SIZE, Set.of()).orElseThrow().contains("loot 'box'"));
        }

        @Test
        void problemRejectsAnAnchorWhereTheTemplateHasNoBlock() {
            Set<PointEntity> blocks = Set.of(new PointEntity(0, 0, 0));

            assertEquals(
                    Optional.empty(), anchored(new PointEntity(0, 0, 0)).problem(SIZE, blocks));
            assertTrue(
                    anchored(new PointEntity(1, 0, 0))
                            .problem(SIZE, blocks)
                            .orElseThrow()
                            .contains("no block"));
        }
    }
}
