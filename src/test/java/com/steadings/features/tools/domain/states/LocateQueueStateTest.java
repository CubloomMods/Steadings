package com.steadings.features.tools.domain.states;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class LocateQueueStateTest {
    private static final UUID ALEX = new UUID(0, 1);
    private static final UUID STEVE = new UUID(0, 2);

    private static Optional<Map.Entry<UUID, String>> turn(UUID player, String search) {
        return Optional.of(Map.entry(player, search));
    }

    @Nested
    @DisplayName("Method next() behaves correctly")
    class NextMethod {
        @Test
        void nextGivesEachPlayerATurnInTheOrderTheyCame() {
            LocateQueueState<String> queue = new LocateQueueState<>();
            queue.put(ALEX, "a");
            queue.put(STEVE, "s");

            assertEquals(turn(ALEX, "a"), queue.next());
            assertEquals(turn(STEVE, "s"), queue.next());
            assertEquals(turn(ALEX, "a"), queue.next());
        }

        @Test
        void nextGivesNothingWhenNobodySearches() {
            assertEquals(Optional.empty(), new LocateQueueState<String>().next());
        }
    }

    @Nested
    @DisplayName("Method put() behaves correctly")
    class PutMethod {
        @Test
        void putReplacesThePlayersEarlierSearch() {
            LocateQueueState<String> queue = new LocateQueueState<>();
            queue.put(ALEX, "first");
            queue.put(ALEX, "second");

            assertEquals(List.of(ALEX), queue.players());
            assertEquals(turn(ALEX, "second"), queue.next());
        }
    }

    @Nested
    @DisplayName("Method remove() behaves correctly")
    class RemoveMethod {
        @Test
        void removeTakesOutOnlyThatPlayersSearch() {
            LocateQueueState<String> queue = new LocateQueueState<>();
            queue.put(ALEX, "a");
            queue.put(STEVE, "s");

            assertEquals(Optional.of("a"), queue.remove(ALEX));
            assertEquals(Optional.empty(), queue.remove(ALEX));
            assertEquals(List.of(STEVE), queue.players());
            queue.remove(STEVE);
            assertTrue(queue.isEmpty());
        }
    }
}
