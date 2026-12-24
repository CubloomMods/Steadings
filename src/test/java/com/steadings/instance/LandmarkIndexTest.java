package com.steadings.instance;

import com.steadings.resident.Resident;
import com.steadings.resident.ResidentPolicy;
import com.steadings.resident.ResidentSlot;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LandmarkIndexTest {
    private final LandmarkIndex index = new LandmarkIndex();

    private LandmarkRecord add(String type, int x, int z) {
        LandmarkRecord record = new LandmarkRecord(type, Point.chunkKey(x >> 4, z >> 4), new Point(x, 64, z),
                Optional.of(new Point(x, 64, z)), false, List.of(), com.steadings.reaction.Reactions.NONE);
        assertTrue(index.register(record));
        return record;
    }

    @Test
    void registeringAKnownLandmarkKeepsWhatIsKnown() {
        LandmarkRecord first = add("s:a", 0, 0);
        index.destroyAt(new Point(0, 64, 0));

        boolean added = index.register(new LandmarkRecord("s:a", first.startChunk(), first.position(), first.anchor(), false, List.of(), com.steadings.reaction.Reactions.NONE));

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
    void distanceIsMeasuredOverBothGroundAxes() {
        LandmarkRecord record = add("s:a", 30, 40);

        assertEquals(Optional.of(record), index.nearest("s:a", 0, 0, 50));
        assertEquals(Optional.empty(), index.nearest("s:a", 0, 0, 49));
    }

    @Test
    void extremeArgumentsFindNothing() {
        add("s:a", 0, 0);

        assertEquals(Optional.empty(), index.nearest("s:a", 0, 0, -5));
        assertEquals(Optional.empty(), index.nearest("s:a", Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE));
    }

    @Test
    void losingOneAnchorKeepsItsNeighbours() {
        LandmarkRecord lost = add("s:a", 1, 1);
        LandmarkRecord kept = add("s:b", 3, 1);

        assertEquals(List.of(lost), index.destroyAt(lost.position()));
        assertEquals(List.of(kept), index.anchoredIn(Point.chunkKey(0, 0)));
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
    void destructionCancelsWaitingResidentsAndKeepsTheLivingOnes() {
        Resident returning = new Resident("a:b", Optional.empty(), Optional.of(10), ResidentPolicy.NATIVE);
        ResidentSlot waiting = new ResidentSlot("guard", new Point(20, 64, 0), 0, returning);
        ResidentSlot living = new ResidentSlot("cook", new Point(21, 64, 0), 0, returning);
        living.spawned(java.util.UUID.randomUUID());
        LandmarkRecord record = new LandmarkRecord("s:a", 0, new Point(0, 64, 0), Optional.of(new Point(0, 64, 0)), false,
                List.of(waiting, living), com.steadings.reaction.Reactions.NONE);
        index.register(record);

        assertEquals(List.of(record), index.markedIn(Point.chunkKey(1, 0)));
        assertEquals(List.of(), index.markedIn(Point.chunkKey(0, 0)));
        assertEquals(Optional.of(living), record.slot(new Point(21, 64, 0)));
        index.destroyAt(new Point(0, 64, 0));

        assertFalse(waiting.pending());
        assertTrue(living.alive());
    }

    @Test
    void aFallenAnchorIsWhereItsLandmarkIsFromThenOn() {
        LandmarkRecord record = add("s:a", 3, 5);

        assertTrue(index.moveAnchor(new Point(3, 64, 5), new Point(3, 63, 5)));

        assertEquals(Optional.of(new Point(3, 63, 5)), record.anchor());
        assertEquals(new Point(3, 63, 5), record.position());
        assertEquals(List.of(), index.destroyAt(new Point(3, 64, 5)));
        assertEquals(List.of(record), index.destroyAt(new Point(3, 63, 5)));
    }

    @Test
    void anAnchorCanFallAgainAndIsStillFound() {
        LandmarkRecord record = add("s:a", -3, -5);

        assertTrue(index.moveAnchor(new Point(-3, 64, -5), new Point(-3, 63, -5)));
        assertTrue(index.moveAnchor(new Point(-3, 63, -5), new Point(-3, -12, -5)));

        assertEquals(Optional.of(record), index.nearest("s:a", -3, -5, 0));
        assertEquals(List.of(record), index.anchoredIn(Point.chunkKey(-1, -1)));
        assertEquals(List.of(record), index.destroyAt(new Point(-3, -12, -5)));
    }

    @Test
    void onlyTheAnchorThatFellIsMoved() {
        LandmarkRecord fallen = add("s:a", 3, 5);
        LandmarkRecord beside = add("s:b", 4, 5);

        assertTrue(index.moveAnchor(new Point(3, 64, 5), new Point(3, 10, 5)));

        assertEquals(Optional.of(new Point(4, 64, 5)), beside.anchor());
        assertEquals(Optional.of(new Point(3, 10, 5)), fallen.anchor());
    }

    @Test
    void aBlockThatIsNoStandingLandmarksAnchorMovesNothing() {
        LandmarkRecord record = add("s:a", 3, 5);

        assertFalse(index.moveAnchor(new Point(3, 65, 5), new Point(3, 60, 5)));
        index.destroyAt(new Point(3, 64, 5));
        assertFalse(index.moveAnchor(new Point(3, 64, 5), new Point(3, 63, 5)));

        assertEquals(Optional.of(new Point(3, 64, 5)), record.anchor());
    }

    @Test
    void anAnchorDoesNotMoveSideways() {
        add("s:a", 3, 5);

        assertThrows(IllegalArgumentException.class, () -> index.moveAnchor(new Point(3, 64, 5), new Point(4, 64, 5)));
        assertThrows(IllegalArgumentException.class, () -> index.moveAnchor(new Point(3, 64, 5), new Point(3, 64, 6)));
    }

    @Test
    void aRealAnchorIsWatchedUntilItsLandmarkIsDestroyedAndFollowedWhereverItLands() {
        LandmarkRecord record = new LandmarkRecord("s:r", 0, new Point(15, 64, 5), Optional.of(new Point(15, 64, 5)), false,
                List.of(), com.steadings.reaction.Reactions.NONE);
        record.anchoredBy(new RealAnchor(com.steadings.anchor.AnchorSettings.NONE, "minecraft:sand", Optional.empty()));
        index.register(record);
        add("s:a", 1, 1);

        assertEquals(List.of(record), index.realAnchored());
        index.relocate(record, new Point(16, 40, 5));
        assertEquals(List.of(), index.destroyAt(new Point(15, 64, 5)));
        assertEquals(List.of(), index.anchoredIn(Point.chunkKey(0, 0)).stream().filter(record::equals).toList());
        assertEquals(List.of(record), index.destroyAt(new Point(16, 40, 5)));
        assertEquals(List.of(), index.destroyAt(new Point(16, 40, 5)));
        assertEquals(List.of(), index.realAnchored());
    }

    @Test
    void unknownIsNotDestroyed() {
        add("s:a", 0, 0);

        assertTrue(index.get("s:a", Point.chunkKey(5, 5)).isEmpty());
        assertTrue(index.get("s:b", 0).isEmpty());
    }

    @Test
    void aLandmarkWithoutAnAnchorIsListedButNeverAnchored() {
        index.register(new LandmarkRecord("s:a", 0, new Point(3, 64, 3), Optional.empty(), false, List.of(), com.steadings.reaction.Reactions.NONE));

        assertEquals(List.of(), index.destroyAt(new Point(3, 64, 3)));
        assertTrue(index.nearest("s:a", 0, 0, 10).isPresent());
        assertEquals(1, index.all().size());
    }
}
