package com.steadings.features.reaction.domain.usecases;

import com.steadings.features.reaction.domain.entities.LandmarkMemoryEntity;
import com.steadings.features.reaction.domain.gateways.ReinforcementGateway;
import java.util.Optional;
import java.util.UUID;

/** What one spawn action needs. */
public record SpawnReinforcementsParams(
        /** The landmark's memory, which counts the places taken. */
        LandmarkMemoryEntity memory,
        /** Names the spawn action among all of the landmark's. */
        String group,
        /** How many the action brings at once. */
        int count,
        /** How many of this action may be alive. */
        int maxAlive,
        /** How many the landmark may have alive over all actions. */
        int landmarkLimit,
        /** Where they appear. */
        String dimension,
        /** The player they are sent after. */
        Optional<UUID> target,
        /** The game's side. */
        ReinforcementGateway stage) {}
