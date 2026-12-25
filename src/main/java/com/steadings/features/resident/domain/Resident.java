package com.steadings.features.resident.domain;

import java.util.Optional;
import java.util.Set;

/**
 * Who stands in a slot: an entity id (any mod), optional extra entity data as SNBT, and how long
 * after its death the next one comes. Without a delay nobody comes back. The policy says what
 * differs from its native behaviour.
 */
public record Resident(
        String entity,
        Optional<String> nbt,
        Optional<Integer> respawnSeconds,
        ResidentPolicy policy) {
    /**
     * Entity data that decides identity, placement or lifetime: the landmark sets these, a
     * resident's nbt never does.
     */
    public static final Set<String> PROTECTED_NBT_KEYS =
            Set.of(
                    "id",
                    "UUID",
                    "Pos",
                    "Motion",
                    "Rotation",
                    "OnGround",
                    "Passengers",
                    "PersistenceRequired",
                    "Leash",
                    "leash");
}
