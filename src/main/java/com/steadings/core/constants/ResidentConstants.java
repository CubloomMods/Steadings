package com.steadings.core.constants;

import static com.steadings.core.constants.ModConstants.MOD_ID;

/** Named values of the resident code. */
public final class ResidentConstants {
    public static final long FOREVER = -1;
    public static final String RESIDENT_MARKER_PREFIX = "steadings:";

    /** The due time of a slot that waits for nothing. */
    public static final long NOTHING_DUE = -1;

    public static final long TICKS_PER_SECOND = 20;
    public static final double LEAST_RANGE = 16;
    public static final double FLEE_NEAR = 16;
    public static final int FLEE_AWAY = 16;
    public static final int FLEE_AWAY_HEIGHT = 7;
    public static final double GOAL_SPEED = 1.25;
    public static final float BRAIN_SPEED = 0.75F;
    public static final String RESIDENT_TAG = MOD_ID;
    public static final int ENTITIES_LOADING_RETRY_TICKS = 20;
    public static final int HOME_GOAL_PRIORITY = 5;
    public static final double HOME_GOAL_SPEED = 1.0;

    /** Ahead of everything else a mob does. */
    public static final int GRUDGE_PRIORITY = -1;

    private ResidentConstants() {}
}
