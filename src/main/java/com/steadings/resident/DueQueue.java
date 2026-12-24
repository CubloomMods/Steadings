package com.steadings.resident;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Things to look at once their time has come. Looking at an idle queue costs one comparison; the
 * same entry is held only once.
 */
final class DueQueue<T> {
    private record Entry<T>(long due, T item) {}

    private final PriorityQueue<Entry<T>> order =
            new PriorityQueue<>(Comparator.comparingLong(Entry::due));
    private final Set<Entry<T>> held = new HashSet<>();

    void add(long due, T item) {
        Entry<T> entry = new Entry<>(due, item);
        if (held.add(entry)) order.add(entry);
    }

    Optional<T> poll(long now) {
        Entry<T> first = order.peek();
        if (first == null || first.due() > now) return Optional.empty();
        order.poll();
        held.remove(first);
        return Optional.of(first.item());
    }

    void clear() {
        order.clear();
        held.clear();
    }
}
