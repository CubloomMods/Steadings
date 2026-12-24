package com.steadings.features.resident.domain;

import java.util.Optional;

/**
 * Remembers what was last put into a place that others write to as well, such as a brain memory, so
 * that only that is taken out again. The very object counts, not an equal one.
 */
public final class Claim<T> {
    private T written;

    /**
     * @return the value, to be written
     */
    public T claim(T value) {
        written = value;
        return value;
    }

    /**
     * Lets go. @return whether the place still holds what was claimed, so that it is the claimant's
     * to clear
     */
    public boolean release(Optional<? extends T> current) {
        boolean own = written != null && current.orElse(null) == written;
        written = null;
        return own;
    }
}
