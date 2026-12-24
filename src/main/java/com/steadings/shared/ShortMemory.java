package com.steadings.shared;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * What was noted about something a few ticks ago. Once it is too old it is dropped, so that nothing
 * keeps it in memory.
 */
public final class ShortMemory<K, V> {
    private record Noted<V>(V value, long when) {}

    private final Map<K, Noted<V>> noted = new HashMap<>();
    private final long ticks;

    /**
     * @param ticks how long after it was noted a value is still given
     */
    public ShortMemory(long ticks) {
        this.ticks = ticks;
    }

    /** Remembers a value from this game time on, replacing what the key had. */
    public void note(K key, V value, long now) {
        noted.put(key, new Noted<>(value, now));
    }

    /** The value noted for the key, unless it is too old. */
    public Optional<V> recall(K key, long now) {
        return Optional.ofNullable(noted.get(key))
                .filter(held -> now - held.when() <= ticks)
                .map(Noted::value);
    }

    /** Drops every value that is too old. */
    public void forgetOld(long now) {
        noted.values().removeIf(held -> now - held.when() > ticks);
    }

    /** Forgets everything. */
    public void clear() {
        noted.clear();
    }

    /** How many values are held, old ones not yet dropped included. */
    public int size() {
        return noted.size();
    }
}
