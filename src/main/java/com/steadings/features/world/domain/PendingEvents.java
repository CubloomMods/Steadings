package com.steadings.features.world.domain;

import static com.steadings.core.constants.EventConstants.MAX_DEPTH;

import com.steadings.core.constants.Enums.LandmarkEventKind;
import com.steadings.features.event.LandmarkEvent;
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
     * Hands events over one by one. What happens while one is handled counts as caused by it. A
     * reaction may set off reactions once; what those set off is not handed over, or a rule that
     * hurts a resident would answer itself for ever. A destruction is always handed over, as it can
     * only happen once.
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
                                .map(LandmarkEvent.ResidentRef::entity)
                                .filter(entity::equals)
                                .isPresent());
    }

    /**
     * Empties the queue, so that whatever happens while the result is delivered waits for the next
     * time.
     *
     * @param actedOn whether anything answers an event, such as a landmark's reactions
     * @param commit saves a dimension's landmark state; asked once, and only for a dimension with a
     *     durable event that is acted on
     * @return what may be delivered: such an event of a dimension that could not be saved is lost
     *     rather than repeated later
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
