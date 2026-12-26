package com.steadings.features.reaction.domain;

import static com.steadings.core.constants.ReactionConstants.LANDMARK_LIMIT;
import static com.steadings.core.constants.ReactionConstants.MAX_STANDING;
import static com.steadings.core.constants.ReactionConstants.MIN_STANDING;
import static com.steadings.core.constants.ReactionConstants.SPAWN_HEIGHT;
import static com.steadings.core.constants.ReactionConstants.SPAWN_REACH;

/**
 * The bounds one landmark's reactions work within.
 *
 * @param reach how far sideways from the centre a reinforcement may appear
 * @param height how far above or below the centre a reinforcement may appear
 * @param alive most reinforcements the landmark has alive, over all its rules
 * @param minStanding lowest standing a player can have
 * @param maxStanding highest standing a player can have
 */
public record Limits(int reach, int height, int alive, int minStanding, int maxStanding) {
    /** What a landmark file that says nothing gets. */
    public static final Limits USUAL =
            new Limits(SPAWN_REACH, SPAWN_HEIGHT, LANDMARK_LIMIT, MIN_STANDING, MAX_STANDING);
}
