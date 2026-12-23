package com.steadings.event;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Events waiting for the end of the tick, in the order they happened. Never saved. Server thread only. */
final class PendingEvents {
    private final List<LandmarkEvent> events = new ArrayList<>();

    void add(LandmarkEvent event) {
        events.add(event);
    }

    /**
     * Empties the queue, so that whatever happens while the result is delivered waits for the next time.
     *
     * @param commit saves a dimension's landmark state; asked once, and only for a dimension with a durable event
     * @return what may be delivered: a durable event of a dimension that could not be saved is lost rather than repeated later
     */
    List<LandmarkEvent> take(Predicate<String> commit) {
        List<LandmarkEvent> taken = List.copyOf(events);
        events.clear();
        Map<String, Boolean> saved = new HashMap<>();
        return taken.stream()
                .filter(event -> !event.kind().durable() || saved.computeIfAbsent(event.dimension(), commit::test))
                .toList();
    }

    /** @return how many events were dropped */
    int discard() {
        int dropped = events.size();
        events.clear();
        return dropped;
    }
}
