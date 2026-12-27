package com.steadings.features.reaction.domain.gateways;

import com.steadings.features.reaction.domain.entities.ReinforcementEntity;
import java.util.List;

/** The game's side of bringing reinforcements. */
public interface ReinforcementGateway {
    /** Whether one is certainly gone: where it was last seen is loaded and it is nowhere. */
    boolean vanished(ReinforcementEntity one);

    /**
     * Makes and places up to {@code wanted} of them, fewer when there is no room, and none where
     * nobody is there to see them.
     */
    List<ArrivalGateway> prepare(int wanted);

    /** Marks the landmark state as changed, so that it is saved. */
    void changed();

    /** Told that the game did not allow one to be added. */
    void refused();

    /** Told that adding one threw; its place stays taken while it may be there. */
    void failed(RuntimeException error);
}
