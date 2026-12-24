package com.steadings.quicksand;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuicksandSpotsTest {
    private final QuicksandSpots spots = new QuicksandSpots();

    @Test
    void aSpotIsOnlyInItsOwnDimension() {
        assertTrue(spots.none());

        assertTrue(spots.set("overworld", Set.of(7L)));

        assertFalse(spots.none());
        assertTrue(spots.at("overworld", 7L));
        assertFalse(spots.at("overworld", 8L));
        assertFalse(spots.at("nether", 7L));
    }

    @Test
    void onlyAChangeIsReportedAsOne() {
        assertFalse(spots.set("overworld", Set.of()));
        spots.set("overworld", Set.of(7L));

        assertFalse(spots.set("overworld", Set.of(7L)));
        assertTrue(spots.set("overworld", Set.of(8L)));
        assertEquals(Set.of(8L), spots.in("overworld"));
    }

    @Test
    void beingToldOfOneDimensionForgetsTheOthers() {
        spots.set("nether", Set.of(9L));

        spots.only("overworld", Set.of(7L));

        assertTrue(spots.at("overworld", 7L));
        assertFalse(spots.at("nether", 9L));
        spots.only("overworld", Set.of());
        assertTrue(spots.none());
    }

    @Test
    void theLastSpotGoingLeavesNone() {
        spots.set("overworld", Set.of(7L));
        spots.set("nether", Set.of(9L));

        spots.set("overworld", Set.of());
        assertTrue(spots.at("nether", 9L));
        spots.clear();

        assertTrue(spots.none());
    }
}
