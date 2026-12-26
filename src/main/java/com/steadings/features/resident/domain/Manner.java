package com.steadings.features.resident.domain;

import static com.steadings.core.constants.ResidentConstants.FLEE_AWAY;
import static com.steadings.core.constants.ResidentConstants.FLEE_NEAR;
import static com.steadings.core.constants.ResidentConstants.HOME_GOAL_SPEED;
import static com.steadings.core.constants.ResidentConstants.LEAST_RANGE;

import com.steadings.core.constants.Enums.Facing;

/**
 * How a resident stands and moves.
 *
 * @param facing which way it looks when it appears, as the building was saved
 * @param homeSpeed walking speed on its way home
 * @param chaseRange blocks a grudge chase covers at least, however short the mob's own range
 * @param fleeNear how near a player must be for it to flee
 * @param fleeAway how far it looks for a place to flee to
 * @param fleeSpeed how fast it flees, compared with the usual
 */
public record Manner(
        Facing facing,
        double homeSpeed,
        double chaseRange,
        double fleeNear,
        int fleeAway,
        double fleeSpeed) {
    /** What a landmark file that says nothing gets. */
    public static final Manner USUAL =
            new Manner(Facing.NORTH, HOME_GOAL_SPEED, LEAST_RANGE, FLEE_NEAR, FLEE_AWAY, 1.0);
}
