package com.steadings.shared.domain.queues;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class DueQueueTest {
    private final DueQueue<String> queue = new DueQueue<>();

    @Nested
    @DisplayName("Method poll() behaves correctly")
    class PollMethod {
        @Test
        void pollReturnsEntriesInTimeOrderAndNotEarly() {
            queue.add(20, "late");
            queue.add(10, "early");

            assertEquals(Optional.empty(), queue.poll(9));
            assertEquals(Optional.of("early"), queue.poll(20));
            assertEquals(Optional.of("late"), queue.poll(20));
            assertEquals(Optional.empty(), queue.poll(20));
        }
    }

    @Nested
    @DisplayName("Method add() behaves correctly")
    class AddMethod {
        @Test
        void addHoldsAnEntryOnceButTakesItAgainAfterItCameOut() {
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
}
