package com.steadings.features.world.usecases;

import java.util.Optional;
import java.util.UUID;

/** The game's side of filling one resident slot. */
public interface SlotStage {
    /** Whether the chunk of the slot's position is loaded. */
    boolean positionLoaded();

    /** Whether the entities of that chunk are loaded too, so that nobody is spawned twice. */
    boolean entitiesLoaded();

    /** Puts a resident at the position, or nothing when the game or another mod refuses it. */
    Optional<UUID> spawn();

    /** Sets up the resident just spawned, once the slot names it. */
    void settle();

    /** Marks the landmark state as changed, so that it is saved. */
    void changed();
}
