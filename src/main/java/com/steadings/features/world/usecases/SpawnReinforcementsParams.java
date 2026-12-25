package com.steadings.features.world.usecases;

import com.steadings.features.reaction.domain.LandmarkMemory;
import java.util.Optional;
import java.util.UUID;

/**
 * What one spawn action needs.
 *
 * @param memory the landmark's memory, which counts the places taken
 * @param group names the spawn action among all of the landmark's
 * @param count how many the action brings at once
 * @param maxAlive how many of this action may be alive
 * @param landmarkLimit how many the landmark may have alive over all actions
 * @param dimension where they appear
 * @param target the player they are sent after
 * @param stage the game's side
 */
public record SpawnReinforcementsParams(
        LandmarkMemory memory,
        String group,
        int count,
        int maxAlive,
        int landmarkLimit,
        String dimension,
        Optional<UUID> target,
        ReinforcementStage stage) {}
