package com.steadings.features.reaction.domain.entities;

import java.util.Optional;
import java.util.UUID;

/** One that a reaction brought, for as long as it is counted against the limits. */
public record ReinforcementEntity(
        UUID id,
        /** The spawn action that brought it. */
        String group,
        /** Where it was last seen. */
        String dimension,
        /** The chunk it was last seen in. */
        long chunk,
        /** The player it was sent after. */
        Optional<UUID> target) {
    /** This reinforcement, last seen at another place. */
    public ReinforcementEntity seen(String dimension, long chunk) {
        return new ReinforcementEntity(id, group, dimension, chunk, target);
    }

    /** This reinforcement under another entity id, after its mob turned into something else. */
    public ReinforcementEntity as(UUID other) {
        return new ReinforcementEntity(other, group, dimension, chunk, target);
    }
}
