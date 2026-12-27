package com.steadings.features.reaction.domain.gateways;

import java.util.UUID;

/** A reinforcement that is made and placed, but not yet in the world. */
public interface ArrivalGateway {
    /** The entity's id, under which its place is counted. */
    UUID id();

    /** The chunk it will stand in. */
    long chunk();

    /**
     * Adds it to the world.
     *
     * @return false when the game or another mod refused it
     */
    boolean add();
}
