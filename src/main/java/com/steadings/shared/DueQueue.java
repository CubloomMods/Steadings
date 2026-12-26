package com.steadings.shared;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Things to look at once their time has come. Looking at an idle queue costs one comparison; the
 * same entry is held only once.
 */
public final class DueQueue<T> {

    private final PriorityQueue<DueEntry<T>> order =
            new PriorityQueue<>(Comparator.comparingLong(DueEntry::due));
    private final Set<DueEntry<T>> held = new HashSet<>();

    /** Queues an item for a game time. The same item at the same time is held once. */
    public void add(long due, T item) {
        DueEntry<T> entry = new DueEntry<>(due, item);
        if (held.add(entry)) order.add(entry);
    }

    /** Takes the earliest item whose time has come, or nothing when none is due. */
    public Optional<T> poll(long now) {
        DueEntry<T> first = order.peek();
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
