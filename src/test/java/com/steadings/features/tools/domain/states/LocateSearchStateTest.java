package com.steadings.features.tools.domain.states;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class LocateSearchStateTest {
    /** A placement is a map from "x,z" to the distance of what stands in that cell. */
    @SafeVarargs
    private static Optional<Long> search(int rings, Map<String, Long>... placements) {
        LocateSearchState<Map<String, Long>, Long> state =
                new LocateSearchState<>(
                        rings,
                        List.of(placements),
                        (placement, x, z) -> Optional.ofNullable(placement.get(x + "," + z)),
                        Long::longValue);
        while (!state.done()) state.advance();
        return state.found();
    }

    /** The cells a search of one placement without matches looks at, in order. */
    private static List<String> walk(int rings) {
        List<String> asked = new ArrayList<>();
        LocateSearchState<String, Long> state =
                new LocateSearchState<>(
                        rings,
                        List.of("only"),
                        (placement, x, z) -> {
                            asked.add(x + "," + z);
                            return Optional.empty();
                        },
                        Long::longValue);
        while (!state.done()) state.advance();
        return asked;
    }

    @Nested
    @DisplayName("Method advance() behaves correctly")
    class AdvanceMethod {
        @Test
        void advanceWalksRingsOutwardsInTheOrderOfLocate() {
            assertEquals(
                    List.of("0,0", "-1,-1", "-1,0", "-1,1", "0,-1", "0,1", "1,-1", "1,0", "1,1"),
                    walk(1));
        }

        @Test
        void advanceWalksAWiderRingWholeAndOnce() {
            List<String> asked = walk(3);

            assertEquals(49, asked.size());
            assertEquals(49, Set.copyOf(asked).size());
        }

        @Test
        void advanceLooksAtOneCellEachCall() {
            List<String> asked = new ArrayList<>();
            LocateSearchState<String, Long> state =
                    new LocateSearchState<>(
                            2,
                            List.of("only"),
                            (placement, x, z) -> {
                                asked.add(x + "," + z);
                                return Optional.empty();
                            },
                            Long::longValue);

            state.advance();
            state.advance();

            assertEquals(2, asked.size());
            assertFalse(state.done());
        }

        @Test
        void advanceGoesOnPastACellThatDoesNotCount() {
            assertEquals(Optional.of(7L), search(5, Map.of("2,0", 7L)));
        }

        @Test
        void advancePrefersAnInnerRingOverACloserHitFurtherOut() {
            assertEquals(Optional.of(90L), search(5, Map.of("1,0", 90L, "2,0", 10L)));
        }

        @Test
        void advanceTakesTheFirstHitOfARing() {
            assertEquals(Optional.of(90L), search(5, Map.of("-1,0", 90L, "1,0", 10L)));
        }

        @Test
        void advanceTakesTheClosestPlacementOfARing() {
            assertEquals(Optional.of(10L), search(5, Map.of("-1,0", 90L), Map.of("1,0", 10L)));
        }

        @Test
        void advanceFindsNothingBeyondTheLastRingOrWithoutPlacements() {
            assertEquals(Optional.empty(), search(1, Map.of("2,0", 7L)));
            assertEquals(Optional.of(7L), search(2, Map.of("2,0", 7L)));
            assertEquals(Optional.empty(), search(3));
        }
    }

    @Nested
    @DisplayName("Method found() behaves correctly")
    class FoundMethod {
        @Test
        void foundGivesNothingUntilTheRingIsFinished() {
            LocateSearchState<String, Long> state =
                    new LocateSearchState<>(
                            0,
                            List.of("first", "second"),
                            (placement, x, z) -> Optional.of(1L),
                            Long::longValue);

            state.advance();
            assertEquals(Optional.empty(), state.found());
            state.advance();

            assertEquals(Optional.of(1L), state.found());
        }
    }

    @Nested
    @DisplayName("Method done() behaves correctly")
    class DoneMethod {
        @Test
        void doneStaysAndNoFurtherCellIsLookedAt() {
            List<String> asked = new ArrayList<>();
            LocateSearchState<String, Long> state =
                    new LocateSearchState<>(
                            0,
                            List.of("only"),
                            (placement, x, z) -> {
                                asked.add(x + "," + z);
                                return Optional.empty();
                            },
                            Long::longValue);

            state.advance();
            state.advance();

            assertTrue(state.done());
            assertEquals(List.of("0,0"), asked);
        }
    }
}
