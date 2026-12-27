package com.steadings.features.reaction.domain.entities;

import static com.steadings.core.constants.Constants.Reaction.LANDMARK_LIMIT;
import static com.steadings.core.constants.Constants.Reaction.MAX_STANDING;
import static com.steadings.core.constants.Constants.Reaction.MIN_STANDING;
import static com.steadings.core.constants.Constants.Reaction.SPAWN_HEIGHT;
import static com.steadings.core.constants.Constants.Reaction.SPAWN_REACH;

/** The bounds one landmark's reactions work within. */
public record LimitsEntity(
        /** How far sideways from the centre a reinforcement may appear. */
        int reach,
        /** How far above or below the centre a reinforcement may appear. */
        int height,
        /** The most reinforcements the landmark has alive, over all its rules. */
        int alive,
        /** The lowest standing a player can have. */
        int minStanding,
        /** The highest standing a player can have. */
        int maxStanding) {
    /** What a landmark file that says nothing gets. */
    public static final LimitsEntity USUAL =
            new LimitsEntity(SPAWN_REACH, SPAWN_HEIGHT, LANDMARK_LIMIT, MIN_STANDING, MAX_STANDING);
}
