package com.steadings.features.resident.domain;

import static com.steadings.core.constants.ResidentConstants.FOREVER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.core.constants.GrudgeStance;
import com.steadings.features.instance.Point;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ResidentSlotTest {
    private final UUID first = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    private static ResidentSlot slot(Integer respawnSeconds) {
        return new ResidentSlot(
                "guard",
                new Point(0, 0, 0),
                0,
                new Resident(
                        "a:b",
                        Optional.empty(),
                        Optional.ofNullable(respawnSeconds),
                        ResidentPolicy.NATIVE));
    }

    @Test
    void aNewSlotIsDueAtOnceAndNotAfterItsSpawn() {
        ResidentSlot slot = slot(null);
        assertEquals(0, slot.due());

        slot.spawned(first);

        assertFalse(slot.pending());
        assertTrue(slot.alive());
    }

    @Test
    void theOccupantsDeathStartsTheDelay() {
        ResidentSlot slot = slot(10);
        slot.spawned(first);

        assertTrue(slot.died(first, 1000, true));

        assertEquals(1200, slot.due());
        assertFalse(slot.alive());
    }

    @Test
    void withoutADelayOrOnADestroyedLandmarkNobodyComesBack() {
        ResidentSlot noRespawn = slot(null);
        ResidentSlot destroyed = slot(10);
        noRespawn.spawned(first);
        destroyed.spawned(first);

        assertTrue(noRespawn.died(first, 1000, true));
        assertTrue(destroyed.died(first, 1000, false));

        assertFalse(noRespawn.pending());
        assertFalse(destroyed.pending());
    }

    @Test
    void someoneElsesOrASecondDeathIsIgnored() {
        ResidentSlot slot = slot(10);
        slot.spawned(first);

        assertFalse(slot.died(other, 1000, true));
        assertTrue(slot.alive());
        assertTrue(slot.died(first, 1000, true));
        assertFalse(slot.died(first, 5000, true));
        assertEquals(1200, slot.due());
    }

    @Test
    void aRefusedSpawnWaitsForTheDelayOrGivesUp() {
        ResidentSlot returning = slot(10);
        ResidentSlot once = slot(null);

        returning.refused(1000);
        once.refused(1000);

        assertEquals(1200, returning.due());
        assertFalse(once.pending());
    }

    @Test
    void aSlotIsReadyFromItsDueTimeOn() {
        ResidentSlot slot = slot(10);
        slot.spawned(first);
        slot.died(first, 1000, true);

        assertFalse(slot.readyAt(1199));
        assertTrue(slot.readyAt(1200));
    }

    @Test
    void aConvertedResidentIsNotReplacedWhenTheOldDeadlinePasses() {
        ResidentSlot slot = slot(10);
        slot.spawned(first);
        slot.died(first, 1000, true);

        slot.converted(first, other, true);

        assertFalse(slot.readyAt(1200));
        assertFalse(slot.readyAt(Long.MAX_VALUE));
    }

    @Test
    void aGivenUpSlotIsNeverReadyWhileOneWithADelayIsAgain() {
        ResidentSlot once = slot(null);
        ResidentSlot returning = slot(10);

        once.refused(1000);
        returning.refused(1000);

        assertFalse(once.readyAt(Long.MAX_VALUE));
        assertTrue(returning.readyAt(1200));
    }

    @Test
    void aConversionKeepsTheSlotEvenWhenItFollowsTheDeath() {
        ResidentSlot slot = slot(10);
        slot.spawned(first);
        slot.died(first, 1000, true);

        assertFalse(slot.converted(other, UUID.randomUUID(), true));
        assertTrue(slot.converted(first, other, true));

        assertTrue(slot.alive());
        assertFalse(slot.pending());
        assertEquals(Optional.of(other), slot.occupant());
        assertFalse(slot.died(first, 2000, true));
    }

    @Test
    void aDeathStandsWhenWhatFollowedItNeverJoinedTheWorld() {
        ResidentSlot slot = slot(10);
        slot.spawned(first);
        slot.died(first, 1000, true);

        assertFalse(slot.converted(first, other, false));

        assertFalse(slot.alive());
        assertEquals(1200, slot.due());
        assertEquals(Optional.of(first), slot.occupant());
    }

    @Test
    void aLivingResidentsOutcomeMayBeAnnouncedBeforeItIsAdded() {
        ResidentSlot slot = slot(10);
        slot.spawned(first);

        assertTrue(slot.converted(first, other, false));

        assertEquals(Optional.of(other), slot.occupant());
        assertTrue(slot.alive());
    }

    @Test
    void theNewestGrudgeForAPlayerWinsAndPastOnesAreForgotten() {
        ResidentSlot slot =
                new ResidentSlot(
                        "guard",
                        new com.steadings.features.instance.Point(0, 64, 0),
                        0,
                        new Resident(
                                "m:n",
                                java.util.Optional.empty(),
                                java.util.Optional.empty(),
                                ResidentPolicy.NATIVE));
        java.util.UUID player = java.util.UUID.randomUUID();
        Grudge flee = new Grudge(player, GrudgeStance.FLEE, 100, false);

        slot.hold(new Grudge(player, GrudgeStance.ATTACK, FOREVER, true));
        slot.hold(flee);

        assertEquals(java.util.List.of(flee), slot.grudges());
        slot.forgetPastGrudges(99);
        assertEquals(java.util.List.of(flee), slot.grudges());
        slot.forgetPastGrudges(100);
        assertEquals(java.util.List.of(), slot.grudges());
    }

    @Test
    void aRestorePointPutsGrudgesBack() {
        ResidentSlot slot =
                new ResidentSlot(
                        "guard",
                        new com.steadings.features.instance.Point(0, 64, 0),
                        0,
                        new Resident(
                                "m:n",
                                java.util.Optional.empty(),
                                java.util.Optional.empty(),
                                ResidentPolicy.NATIVE));
        Runnable restore = slot.restorePoint();
        slot.hold(new Grudge(java.util.UUID.randomUUID(), GrudgeStance.ATTACK, FOREVER, false));

        restore.run();

        assertEquals(java.util.List.of(), slot.grudges());
    }

    @Test
    void aSlotWhoseResidentLeftStaysEmptyWhateverHappensToThatOne() {
        java.util.UUID who = java.util.UUID.randomUUID();
        ResidentSlot slot =
                new ResidentSlot(
                        "guard",
                        new com.steadings.features.instance.Point(0, 64, 0),
                        0,
                        new Resident(
                                "m:n",
                                java.util.Optional.empty(),
                                java.util.Optional.of(5),
                                ResidentPolicy.NATIVE));
        slot.spawned(who);

        slot.depart();

        assertFalse(slot.open());
        assertFalse(slot.died(who, 10, true));
        assertFalse(slot.converted(who, java.util.UUID.randomUUID(), true));
        assertFalse(slot.pending());
    }

    @Test
    void leavingCanBeTakenBackWhenItCouldNotBeSaved() {
        ResidentSlot slot =
                new ResidentSlot(
                        "guard",
                        new com.steadings.features.instance.Point(0, 64, 0),
                        0,
                        new Resident(
                                "m:n",
                                java.util.Optional.empty(),
                                java.util.Optional.of(5),
                                ResidentPolicy.NATIVE));
        slot.spawned(java.util.UUID.randomUUID());
        Runnable restore = slot.restorePoint();
        slot.depart();

        restore.run();

        assertTrue(slot.alive());
        assertFalse(slot.departed());
    }
}
