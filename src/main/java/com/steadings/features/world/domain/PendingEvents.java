package com.steadings.features.world.domain;

import static com.steadings.core.constants.EventConstants.MAX_DEPTH;

import com.steadings.core.constants.Enums.LandmarkEventKind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Events waiting for the end of the tick, in the order they happened. Never saved. Server thread
 * only.
 */
public final class PendingEvents {

    private final List<LandmarkEvent> events = new ArrayList<>();

    /** How deep what happens now is in reactions to reactions. */
    private int depth;

    /** Queues an event, carrying the reaction depth it was raised at. */
    public void add(LandmarkEvent event) {
        events.add(depth == 0 ? event : event.causedAt(depth));
    }

    /**
     * Hands events over one by one; what happens meanwhile counts as caused by the one handled. A
     * reaction may set off reactions only once, so that no rule answers itself for ever. A
     * destruction is always handed over, as it happens only once.
     */
    public void deliver(
            List<LandmarkEvent> due,
            Consumer<LandmarkEvent> consumer,
            BiConsumer<LandmarkEvent, RuntimeException> failed) {
        for (LandmarkEvent next : due) {
            if (next.depth() > MAX_DEPTH && next.kind() != LandmarkEventKind.DESTROYED) continue;
            depth = next.depth() + 1;
            try {
                consumer.accept(next);
            } catch (RuntimeException broken) {
                failed.accept(next, broken);
            } finally {
                depth = 0;
            }
        }
    }

    /** Takes back the death of one that turned out to live on as something else. */
    public void withdrawDeath(UUID entity) {
        events.removeIf(event ->
                event.kind() == LandmarkEventKind.DIED
                        && event.resident()
                                .map(ResidentRef::entity)
                                .filter(entity::equals)
                                .isPresent());
    }

    /**
     * Empties the queue and returns what may be delivered. {@code actedOn} says whether anything
     * answers an event; {@code commit} saves a dimension's state, once and only for durable events
     * acted on. Such events of a dimension that cannot be saved are lost rather than repeated.
     */
    public List<LandmarkEvent> take(Predicate<LandmarkEvent> actedOn, Predicate<String> commit) {
        List<LandmarkEvent> taken = List.copyOf(events);
        events.clear();
        Map<String, Boolean> saved = new HashMap<>();
        return taken.stream()
                .filter(event ->
                        !event.kind().durable()
                                || !actedOn.test(event)
                                || saved.computeIfAbsent(event.dimension(), commit::test))
                .toList();
    }

    /**
     * @return how many events were dropped
     */
    public int discard() {
        int dropped = events.size();
        events.clear();
        return dropped;
    }
}
