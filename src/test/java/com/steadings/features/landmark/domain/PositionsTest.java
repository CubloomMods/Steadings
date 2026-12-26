package com.steadings.features.landmark.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.shared.Point;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PositionsTest {
    private static final Point SIZE = new Point(3, 4, 5);

    private static Positions anchored(Point anchor) {
        return new Positions(Map.of(), Map.of(), Optional.of(anchor));
    }

    @Nested
    @DisplayName("Method problem() behaves correctly")
    class ProblemMethod {
        @Test
        void problemIsEmptyForPositionsInsideTheSize() {
            var positions =
                    new Positions(
                            Map.of("guard", List.of(new Point(2, 3, 4))),
                            Map.of("box", List.of(new Point(0, 0, 0))),
                            Optional.empty());

            assertEquals(Optional.empty(), positions.problem(SIZE, Set.of()));
        }

        @Test
        void problemNamesAPositionOutsideTheSize() {
            var positions =
                    new Positions(
                            Map.of(), Map.of("box", List.of(new Point(3, 0, 0))), Optional.empty());

            assertTrue(positions.problem(SIZE, Set.of()).orElseThrow().contains("loot 'box'"));
        }

        @Test
        void problemRejectsAnAnchorWhereTheTemplateHasNoBlock() {
            Set<Point> blocks = Set.of(new Point(0, 0, 0));

            assertEquals(Optional.empty(), anchored(new Point(0, 0, 0)).problem(SIZE, blocks));
            assertTrue(
                    anchored(new Point(1, 0, 0))
                            .problem(SIZE, blocks)
                            .orElseThrow()
                            .contains("no block"));
        }
    }
}
