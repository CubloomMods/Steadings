package com.steadings.features.world.usecases;

import com.steadings.features.reaction.domain.Reinforcement;
import java.util.List;

/** The game's side of bringing reinforcements. */
public interface ReinforcementStage {
    /** Whether one is certainly gone: where it was last seen is loaded and it is nowhere. */
    boolean vanished(Reinforcement one);

    /**
     * Makes and places up to {@code wanted} of them, fewer when there is no room, and none where
     * nobody is there to see them.
     */
    List<Arrival> prepare(int wanted);

    /** Marks the landmark state as changed, so that it is saved. */
    void changed();

    /** Told that the game did not allow one to be added. */
    void refused();

    /** Told that adding one threw; its place stays taken while it may be there. */
    void failed(RuntimeException error);
}
