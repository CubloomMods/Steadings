package com.steadings.features.resident.domain;

import static com.steadings.core.constants.Constants.Resident.FLEE_AWAY;
import static com.steadings.core.constants.Constants.Resident.FLEE_NEAR;
import static com.steadings.core.constants.Constants.Resident.HOME_GOAL_SPEED;
import static com.steadings.core.constants.Constants.Resident.LEAST_RANGE;

import com.steadings.core.constants.Enums.Facing;

/** How a resident stands and moves. */
public record Manner(
        /** Which way it looks when it appears, as the building was saved. */
        Facing facing,
        /** Its walking speed on the way home. */
        double homeSpeed,
        /** The least blocks a grudge chase covers. */
        double chaseRange,
        /** How near a player must be for it to flee. */
        double fleeNear,
        /** How far it looks for a place to flee to. */
        int fleeAway,
        /** How fast it flees, compared with the usual. */
        double fleeSpeed) {
    /** What a landmark file that says nothing gets. */
    public static final Manner USUAL =
            new Manner(Facing.NORTH, HOME_GOAL_SPEED, LEAST_RANGE, FLEE_NEAR, FLEE_AWAY, 1.0);
}
