package com.steadings.features.reaction.domain;

import java.util.Optional;
import java.util.UUID;

/**
 * One that a reaction brought, for as long as it is counted against the limits.
 *
 * @param group the spawn action that brought it
 * @param dimension where it was last seen
 * @param chunk the chunk it was last seen in
 * @param target the player it was sent after
 */
public record Reinforcement(
        UUID id, String group, String dimension, long chunk, Optional<UUID> target) {
    /** This reinforcement, last seen at another place. */
    public Reinforcement seen(String dimension, long chunk) {
        return new Reinforcement(id, group, dimension, chunk, target);
    }

    /** This reinforcement under another entity id, after its mob turned into something else. */
    public Reinforcement as(UUID other) {
        return new Reinforcement(other, group, dimension, chunk, target);
    }
}
