package com.steadings.reaction;

import java.util.Optional;

/** The world an event's reactions run in. */
public interface ReactionStage {
    /** The step that would carry out an action now, or empty when it could do nothing. Favor is not asked about: it is only memory. */
    Optional<Step> prepare(Action action);

    /** @return puts back whatever the steps' recording changes, apart from the landmark's memory */
    Runnable restorePoint();

    /** Marks the landmark's state as changed. */
    void changed();

    /** @return whether the landmark's state is on disk now */
    boolean save();
}
