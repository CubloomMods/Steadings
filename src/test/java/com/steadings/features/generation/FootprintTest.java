package com.steadings.features.generation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntBinaryOperator;
import org.junit.jupiter.api.Test;

class FootprintTest {
    @Test
    void theFootprintIsCentredAndTurnsWithTheTemplate() {
        assertEquals(new Footprint(-5, -2, 4, 1), Footprint.centred(0, 0, 10, 4, 0));
        assertEquals(new Footprint(-5, -2, 4, 1), Footprint.centred(0, 0, 10, 4, 2));
        assertEquals(new Footprint(-2, -5, 1, 4), Footprint.centred(0, 0, 10, 4, 1));
        assertEquals(new Footprint(-2, -5, 1, 4), Footprint.centred(0, 0, 10, 4, 3));
    }

    @Test
    void flatGroundAndGentleSlopesAreLevel() {
        Footprint footprint = Footprint.centred(8, 8, 17, 17, 0);

        assertTrue(footprint.level(0, (x, z) -> 64));
        assertTrue(footprint.level(4, (x, z) -> 64 + x / 4));
        assertFalse(footprint.level(3, (x, z) -> 64 + x / 4));
    }

    @Test
    void aCliffUnderAnyEdgeIsSeen() {
        Footprint footprint = new Footprint(0, 0, 47, 47);

        assertFalse(footprint.level(8, (x, z) -> x == 47 ? 20 : 64));
        assertFalse(footprint.level(8, (x, z) -> z == 0 ? 20 : 64));
        assertFalse(footprint.level(8, (x, z) -> x == 0 && z == 47 ? 90 : 64));
    }

    @Test
    void onlyTheTurnedFootprintIsSampled() {
        // A ridge along x beyond the long side of a building that runs along z.
        IntBinaryOperator ridge = (x, z) -> Math.abs(x) > 6 ? 90 : 64;

        assertFalse(Footprint.centred(0, 0, 32, 8, 0).level(4, ridge));
        assertTrue(Footprint.centred(0, 0, 32, 8, 1).level(4, ridge));
    }

    @Test
    void samplingIsBoundedAndCoversTheCorners() {
        List<String> sampled = new ArrayList<>();
        new Footprint(0, 0, 127, 2)
                .level(
                        0,
                        (x, z) -> {
                            sampled.add(x + "," + z);
                            return 0;
                        });

        assertEquals(10, sampled.size());
        assertTrue(sampled.containsAll(List.of("0,0", "127,0", "0,2", "127,2")));
    }

    @Test
    void aOneBlockFootprintTakesOneSampleAndSamplingStopsAtTheAnswer() {
        List<Integer> sampled = new ArrayList<>();
        new Footprint(3, 3, 3, 3).level(0, (x, z) -> sampled.add(x) ? 0 : 1);
        assertEquals(1, sampled.size());

        sampled.clear();
        new Footprint(0, 0, 47, 47)
                .level(
                        0,
                        (x, z) -> {
                            sampled.add(x);
                            return sampled.size();
                        });
        assertEquals(2, sampled.size());
    }

    @Test
    void oneSampledColumnWithFluidAboveItsGroundMakesTheFootprintWet() {
        Footprint footprint = Footprint.centred(0, 0, 16, 16, 0);

        assertTrue(footprint.dry((x, z) -> 63, (x, z) -> 63));
        assertFalse(
                footprint.dry(
                        (x, z) -> 63,
                        (x, z) -> x == footprint.maxX() && z == footprint.maxZ() ? 60 : 63));
    }
}
