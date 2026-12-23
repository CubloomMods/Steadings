package com.steadings.instance;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LandmarkIndexTest {
    private final LandmarkIndex index = new LandmarkIndex();

    private LandmarkRecord add(String type, int x, int z) {
        LandmarkRecord record = new LandmarkRecord(type, Point.chunkKey(x >> 4, z >> 4), new Point(x, 64, z),
                Optional.of(new Point(x, 64, z)), false);
        assertTrue(index.register(record));
        return record;
    }

    @Test
    void registeringAKnownLandmarkKeepsWhatIsKnown() {
        LandmarkRecord first = add("s:a", 0, 0);
        index.destroyAt(new Point(0, 64, 0));

        boolean added = index.register(new LandmarkRecord("s:a", first.startChunk(), first.position(), first.anchor(), false));

        assertFalse(added);
        assertTrue(index.get("s:a", first.startChunk()).orElseThrow().destroyed());
    }

    @Test
    void theNearestActiveLandmarkOfTheTypeIsFoundWithinTheDistance() {
        LandmarkRecord near = add("s:a", 100, 0);
        LandmarkRecord far = add("s:a", 300, 0);
        add("s:b", 1, 0);

        assertEquals(Optional.of(near), index.nearest("s:a", 0, 0, 1000));
        assertEquals(Optional.of(near), index.nearest("s:a", 0, 0, 100));
        assertEquals(Optional.empty(), index.nearest("s:a", 0, 0, 99));
        index.destroyAt(near.position());
        assertEquals(Optional.of(far), index.nearest("s:a", 0, 0, 1000));
        assertEquals(Optional.empty(), index.nearest("s:c", 0, 0, 1000));
    }

    @Test
    void distancesAcrossTheWholeWorldDoNotOverflow() {
        LandmarkRecord record = add("s:a", -29_000_000, -29_000_000);

        assertEquals(Optional.empty(), index.nearest("s:a", 29_000_000, 29_000_000, 1000));
        assertEquals(Optional.of(record), index.nearest("s:a", -29_000_000, -29_000_000, Integer.MAX_VALUE));
    }

    @Test
    void onlyTheAnchorBlockDestroysAndOnlyOnce() {
        LandmarkRecord record = add("s:a", -5, -5);

        assertEquals(List.of(), index.destroyAt(new Point(-5, 65, -5)));
        assertEquals(List.of(record), index.anchoredIn(Point.chunkKey(-1, -1)));
        assertEquals(List.of(record), index.destroyAt(new Point(-5, 64, -5)));
        assertEquals(List.of(), index.destroyAt(new Point(-5, 64, -5)));
        assertEquals(List.of(), index.anchoredIn(Point.chunkKey(-1, -1)));
    }

    @Test
    void unknownIsNotDestroyed() {
        add("s:a", 0, 0);

        assertTrue(index.get("s:a", Point.chunkKey(5, 5)).isEmpty());
        assertTrue(index.get("s:b", 0).isEmpty());
    }

    @Test
    void aLandmarkWithoutAnAnchorIsListedButNeverAnchored() {
        index.register(new LandmarkRecord("s:a", 0, new Point(3, 64, 3), Optional.empty(), false));

        assertEquals(List.of(), index.destroyAt(new Point(3, 64, 3)));
        assertTrue(index.nearest("s:a", 0, 0, 10).isPresent());
        assertEquals(1, index.all().size());
    }
}
