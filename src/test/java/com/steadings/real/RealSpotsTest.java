package com.steadings.real;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RealSpotsTest {
    private static final RealSpot SWALLOWS = new RealSpot(true, OptionalInt.empty(), Optional.empty());
    private static final RealSpot GLOWS = new RealSpot(false, OptionalInt.of(12), Optional.empty());
    private static final RealSpot DARK = new RealSpot(false, OptionalInt.of(0), Optional.of(false));

    private final RealSpots spots = new RealSpots();

    @Test
    void aSpotIsOnlyInItsOwnDimension() {
        assertTrue(spots.none());

        spots.set("overworld", Map.of(7L, SWALLOWS));

        assertFalse(spots.none());
        assertEquals(SWALLOWS, spots.at("overworld", 7L));
        assertNull(spots.at("overworld", 8L));
        assertNull(spots.at("nether", 7L));
        assertEquals(Map.of(), spots.in("nether"));
    }

    @Test
    void onlyThePositionsThatDifferAreReported() {
        assertEquals(Set.of(), spots.set("overworld", Map.of()));
        assertEquals(Set.of(7L, 8L), spots.set("overworld", Map.of(7L, SWALLOWS, 8L, GLOWS)));

        assertEquals(Set.of(), spots.set("overworld", Map.of(7L, SWALLOWS, 8L, GLOWS)));
        assertEquals(Set.of(8L, 9L), spots.set("overworld", Map.of(7L, SWALLOWS, 8L, DARK, 9L, GLOWS)));
        assertEquals(Set.of(7L, 8L, 9L), spots.set("overworld", Map.of()));
        assertTrue(spots.none());
    }

    @Test
    void beingToldOfOneDimensionForgetsTheOthers() {
        spots.set("nether", Map.of(9L, GLOWS));

        assertEquals(Set.of(7L), spots.only("overworld", Map.of(7L, SWALLOWS)));

        assertNull(spots.at("nether", 9L));
        assertEquals(Set.of(7L), spots.only("overworld", Map.of()));
        assertTrue(spots.none());
    }
}
