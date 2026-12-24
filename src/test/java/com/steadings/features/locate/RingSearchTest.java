package com.steadings.features.locate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RingSearchTest {
    /** A placement is a map from "x,z" to the distance of what stands in that cell. */
    @SafeVarargs
    private static Optional<Long> search(int rings, Map<String, Long>... placements) {
        return RingSearch.first(
                rings,
                List.of(placements),
                (placement, x, z) -> Optional.ofNullable(placement.get(x + "," + z)),
                Long::longValue);
    }

    @Test
    void ringsAreWalkedOutwardsInTheOrderOfLocate() {
        List<String> asked = new ArrayList<>();

        RingSearch.first(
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
    void aWiderRingIsWalkedWholeAndOnce() {
        List<String> asked = new ArrayList<>();

        RingSearch.first(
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
    void aCellThatDoesNotCountLeavesTheSearchGoing() {
        assertEquals(Optional.of(7L), search(5, Map.of("2,0", 7L)));
    }

    @Test
    void anInnerRingWinsOverACloserHitFurtherOut() {
        assertEquals(Optional.of(90L), search(5, Map.of("1,0", 90L, "2,0", 10L)));
    }

    @Test
    void theFirstHitOfARingIsTaken() {
        assertEquals(Optional.of(90L), search(5, Map.of("-1,0", 90L, "1,0", 10L)));
    }

    @Test
    void theClosestPlacementOfARingWins() {
        assertEquals(Optional.of(10L), search(5, Map.of("-1,0", 90L), Map.of("1,0", 10L)));
    }

    @Test
    void nothingIsFoundBeyondTheLastRingOrWithoutPlacements() {
        assertEquals(Optional.empty(), search(1, Map.of("2,0", 7L)));
        assertEquals(Optional.of(7L), search(2, Map.of("2,0", 7L)));
        assertEquals(Optional.empty(), search(3));
    }
}
