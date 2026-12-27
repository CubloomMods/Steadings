package com.steadings.features.reaction.domain.entities;

/**
 * An action that can be done now, split so that all is recorded and saved before anything happens
 * outside the landmark's state.
 */
public record StepEntity(
        /** Changes the landmark's state; run at most once. */
        Runnable record,
        /** What the world notices; run at most once, after recording and any durable save. */
        Runnable perform,
        /** Must not happen again after a restart, so the state is saved first. */
        boolean durable) {
    /** A step part that does nothing. */
    public static final Runnable NOTHING = () -> {};
}
