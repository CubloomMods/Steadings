package com.steadings.features.reaction.domain;

/**
 * An action that can be done now, split so that everything is recorded and saved before anything
 * happens outside the landmark's state.
 *
 * @param record changes the landmark's state; run at most once
 * @param perform what the rest of the world notices; run at most once, and only after the state was
 *     recorded and, if durable, saved
 * @param durable must not happen again after a restart, so the state is saved first
 */
public record Step(Runnable record, Runnable perform, boolean durable) {
    /** A step part that does nothing. */
    public static final Runnable NOTHING = () -> {};
}
