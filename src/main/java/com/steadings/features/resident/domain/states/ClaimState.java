package com.steadings.features.resident.domain.states;

import java.util.Optional;

/** Remembers the value one caller last wrote. */
public final class ClaimState<T> {
    /** The value last written, if any. */
    private Optional<T> written = Optional.empty();

    /** Records a value as written and returns it to be written. */
    public T claim(T value) {
        written = Optional.of(value);
        return value;
    }

    /**
     * Lets go. @return whether the place still holds what was claimed, so that it is the claimant's
     * to clear
     */
    public boolean release(Optional<? extends T> current) {
        boolean own = written.isPresent() && current.orElse(null) == written.get();
        written = Optional.empty();
        return own;
    }
}
