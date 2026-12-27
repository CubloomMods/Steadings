package com.steadings.features.reaction.domain.dtos;

import com.steadings.core.constants.Enums.LandmarkEventKind;
import java.util.Optional;
import java.util.UUID;

/** What rules are matched against. */
public record TriggerDto(
        LandmarkEventKind kind,
        /** The slot of the resident it happened to. */
        Optional<String> slot,
        /** Who is responsible. */
        Optional<UUID> player,
        /** Their name, only while online and safe to put into a command. */
        Optional<String> name,
        /** Whether the landmark was already destroyed when the event was noticed. */
        boolean afterDestruction,
        /** The game time. */
        long now) {}
