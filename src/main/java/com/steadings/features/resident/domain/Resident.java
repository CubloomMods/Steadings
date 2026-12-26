package com.steadings.features.resident.domain;

import java.util.Optional;

/**
 * Who stands in a slot: an entity id (any mod), optional extra entity data as SNBT, and how long
 * after its death the next one comes. Without a delay nobody comes back. The policy says what
 * differs from its native behaviour.
 */
public record Resident(
        String entity,
        Optional<String> nbt,
        Optional<Integer> respawnSeconds,
        ResidentPolicy policy) {}
