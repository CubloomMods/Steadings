package com.steadings.reaction;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LandmarkMemoryTest {
    private final LandmarkMemory memory = new LandmarkMemory();
    private final UUID player = UUID.randomUUID();
    private final LandmarkMemory.Mark mark = new LandmarkMemory.Mark("died/0", Optional.of(player));

    @Test
    void standingStartsAtNothingAndOnlyNonZeroIsKept() {
        assertEquals(0, memory.standing(player));

        memory.favor(player, 5);
        memory.favor(player, -5);

        assertEquals(Map.of(), memory.standings());
    }

    @Test
    void aMarkIsPerRuleAndPlayer() {
        memory.use(mark);

        assertTrue(memory.used(mark));
        assertFalse(memory.used(new LandmarkMemory.Mark("died/0", Optional.empty())));
        assertFalse(memory.used(new LandmarkMemory.Mark("died/1", Optional.of(player))));
    }

    @Test
    void aCooldownEndsAndIsThenForgotten() {
        memory.cool(mark, 100);

        assertTrue(memory.cooling(mark, 99));
        assertFalse(memory.cooling(mark, 100));
        memory.forgetCooled(100);
        assertEquals(Map.of(), memory.coolingDown());
    }

    @Test
    void aRestorePointPutsEverythingBack() {
        memory.favor(player, 3);
        Runnable restore = memory.restorePoint();
        memory.favor(player, 10);
        memory.use(mark);
        memory.cool(mark, 100);

        restore.run();

        assertEquals(3, memory.standing(player));
        assertFalse(memory.used(mark));
        assertFalse(memory.cooling(mark, 0));
    }
}
