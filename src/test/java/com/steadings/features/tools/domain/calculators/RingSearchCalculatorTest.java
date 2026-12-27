package com.steadings.features.tools.domain.calculators;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RingSearchCalculatorTest {
    /** A placement is a map from "x,z" to the distance of what stands in that cell. */
    @SafeVarargs
    private static Optional<Long> search(int rings, Map<String, Long>... placements) {
        return RingSearchCalculator.first(
                rings,
                List.of(placements),
                (placement, x, z) -> Optional.ofNullable(placement.get(x + "," + z)),
                Long::longValue);
    }

    @Nested
    @DisplayName("Method first() behaves correctly")
    class FirstMethod {
        @Test
        void firstWalksRingsOutwardsInTheOrderOfLocate() {
            List<String> asked = new ArrayList<>();

            RingSearchCalculator.first(
                    1,
                    List.of("only"),
                    (placement, x, z) -> {
                        asked.add(x + "," + z);
                        return Optional.<Long>empty();
                    },
                    Long::longValue);

            assertEquals(
                    List.of("0,0", "-1,-1", "-1,0", "-1,1", "0,-1", "0,1", "1,-1", "1,0", "1,1"),
                    asked);
        }

        @Test
        void firstWalksAWiderRingWholeAndOnce() {
            List<String> asked = new ArrayList<>();

            RingSearchCalculator.first(
                    3,
                    List.of("only"),
                    (placement, x, z) -> {
                        asked.add(x + "," + z);
                        return Optional.<Long>empty();
                    },
                    Long::longValue);

            assertEquals(49, asked.size());
            assertEquals(49, Set.copyOf(asked).size());
        }

        @Test
        void firstGoesOnPastACellThatDoesNotCount() {
            assertEquals(Optional.of(7L), search(5, Map.of("2,0", 7L)));
        }

        @Test
        void firstPrefersAnInnerRingOverACloserHitFurtherOut() {
            assertEquals(Optional.of(90L), search(5, Map.of("1,0", 90L, "2,0", 10L)));
        }

        @Test
        void firstTakesTheFirstHitOfARing() {
            assertEquals(Optional.of(90L), search(5, Map.of("-1,0", 90L, "1,0", 10L)));
        }

        @Test
        void firstTakesTheClosestPlacementOfARing() {
            assertEquals(Optional.of(10L), search(5, Map.of("-1,0", 90L), Map.of("1,0", 10L)));
        }

        @Test
        void firstFindsNothingBeyondTheLastRingOrWithoutPlacements() {
            assertEquals(Optional.empty(), search(1, Map.of("2,0", 7L)));
            assertEquals(Optional.of(7L), search(2, Map.of("2,0", 7L)));
            assertEquals(Optional.empty(), search(3));
        }
    }
}
