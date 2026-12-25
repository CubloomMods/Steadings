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
    private record Entry<T>(long due, T item) {}

    private final PriorityQueue<Entry<T>> order =
            new PriorityQueue<>(Comparator.comparingLong(Entry::due));
    private final Set<Entry<T>> held = new HashSet<>();

    /** Queues an item for a game time. The same item at the same time is held once. */
    public void add(long due, T item) {
        Entry<T> entry = new Entry<>(due, item);
        if (held.add(entry)) order.add(entry);
    }

    /** Takes the earliest item whose time has come, or nothing when none is due. */
    public Optional<T> poll(long now) {
        Entry<T> first = order.peek();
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
