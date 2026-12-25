package com.steadings.features.reaction.domain;

import com.steadings.core.constants.Enums.LandmarkEventKind;
import java.util.Optional;
import java.util.UUID;

/**
 * What rules are matched against.
 *
 * @param slot the slot of the resident it happened to
 * @param player who is responsible
 * @param name their name, only while they are online and it is safe to put into a command
 * @param afterDestruction the landmark was already destroyed when the event was noticed
 * @param now game time
 */
public record Trigger(
        LandmarkEventKind kind,
        Optional<String> slot,
        Optional<UUID> player,
        Optional<String> name,
        boolean afterDestruction,
        long now) {}
