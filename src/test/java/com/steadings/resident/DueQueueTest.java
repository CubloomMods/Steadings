package com.steadings.resident;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DueQueueTest {
    private final DueQueue<String> queue = new DueQueue<>();

    @Test
    void entriesComeOutInTimeOrderAndNotEarly() {
        queue.add(20, "late");
        queue.add(10, "early");

        assertEquals(Optional.empty(), queue.poll(9));
        assertEquals(Optional.of("early"), queue.poll(20));
        assertEquals(Optional.of("late"), queue.poll(20));
        assertEquals(Optional.empty(), queue.poll(20));
    }

    @Test
    void theSameEntryIsHeldOnceButMayReturnAfterItCameOut() {
        queue.add(5, "a");
        queue.add(5, "a");

        assertEquals(Optional.of("a"), queue.poll(5));
        assertEquals(Optional.empty(), queue.poll(5));
        queue.add(5, "a");
        assertEquals(Optional.of("a"), queue.poll(5));
        queue.add(5, "a");
        queue.clear();
        assertEquals(Optional.empty(), queue.poll(5));
    }
}
