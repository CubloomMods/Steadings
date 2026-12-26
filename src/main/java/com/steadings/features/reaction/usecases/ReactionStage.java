package com.steadings.features.reaction.usecases;

import com.steadings.features.reaction.domain.Action;
import com.steadings.features.reaction.domain.Step;
import java.util.Optional;

/** The world an event's reactions run in. */
public interface ReactionStage {
    /**
     * The step that would carry out an action now, or empty when it could do nothing. Favor is not
     * asked about: it is only memory.
     *
     * @param place names the action among all of the landmark's, the same after a restart
     */
    Optional<Step> prepare(String place, Action action);

    /** Returns a way to undo what the steps record, apart from the landmark's memory. */
    Runnable restorePoint();

    /** Marks the landmark's state as changed. */
    void changed();

    /** Saves the landmark's state and returns whether it is on disk now. */
    boolean save();
}
