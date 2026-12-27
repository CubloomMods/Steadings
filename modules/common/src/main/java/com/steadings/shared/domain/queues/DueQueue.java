package com.steadings.shared.domain.queues;

import com.steadings.shared.domain.entities.DueEntryEntity;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;

/** Items waiting for a time, each held once. */
public final class DueQueue<T> {

    /** The items by due time. */
    private final PriorityQueue<DueEntryEntity<T>> order =
            new PriorityQueue<>(Comparator.comparingLong(DueEntryEntity::due));

    /** The items held, to refuse a second copy. */
    private final Set<DueEntryEntity<T>> held = new HashSet<>();

    /** Queues an item for a game time. The same item at the same time is held once. */
    public void add(long due, T item) {
        DueEntryEntity<T> entry = new DueEntryEntity<>(due, item);
        if (held.add(entry)) order.add(entry);
    }

    /** Takes the earliest item whose time has come, or nothing when none is due. */
    public Optional<T> poll(long now) {
        DueEntryEntity<T> first = order.peek();
        if (first == null || first.due() > now) return Optional.empty();
        order.poll();
        held.remove(first);
        return Optional.of(first.item());
    }

    /** Forgets everything that waits. */
    public void clear() {
        order.clear();
        held.clear();
    }
}
