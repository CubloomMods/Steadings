package com.steadings.features.reaction.domain.gateways;

import com.steadings.features.reaction.domain.entities.ActionEntity;
import com.steadings.features.reaction.domain.entities.StepEntity;
import java.util.Optional;

/** The world an event's reactions run in. */
public interface ReactionGateway {
    /**
     * The step that would carry out an action now, or empty when it could do nothing. Favor is not
     * asked about: it is only memory.
     *
     * @param place names the action among all of the landmark's, the same after a restart
     */
    Optional<StepEntity> prepare(String place, ActionEntity action);

    /** Returns a way to undo what the steps record, apart from the landmark's memory. */
    Runnable restorePoint();

    /** Marks the landmark's state as changed. */
    void changed();

    /** Saves the landmark's state and returns whether it is on disk now. */
    boolean save();
}
