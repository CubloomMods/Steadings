package com.steadings.core.constants;

import static com.steadings.core.constants.ModConstants.MOD_ID;

/** Named values of the resident code. */
public final class ResidentConstants {
    /** The end time of a grudge that never ends. */
    public static final long FOREVER = -1;

    /** What a structure block's metadata starts with to mark a resident slot. */
    public static final String RESIDENT_MARKER_PREFIX = "steadings:";

    /** The due time of a slot that waits for nothing. */
    public static final long NOTHING_DUE = -1;

    /** Game ticks in one second. */
    public static final long TICKS_PER_SECOND = 20;

    /** The range a grudge chase covers at least, however short the mob's follow range. */
    public static final double LEAST_RANGE = 16;

    /** How near in blocks a player must be for a resident to flee. */
    public static final double FLEE_NEAR = 16;

    /** How far sideways a fleeing resident looks for a place to go. */
    public static final int FLEE_AWAY = 16;

    /** How far up or down a fleeing resident looks for a place to go. */
    public static final int FLEE_AWAY_HEIGHT = 7;

    /** Walking speed of a fleeing mob that moves by goals. */
    public static final double GOAL_SPEED = 1.25;

    /** Walking speed of a fleeing mob that moves by its brain. */
    public static final float BRAIN_SPEED = 0.75F;

    /** Key under which a resident keeps its slot in its persistent data. */
    public static final String RESIDENT_TAG = MOD_ID;

    /** How long to wait before trying again while a chunk's entities are still loading. */
    public static final int ENTITIES_LOADING_RETRY_TICKS = 20;

    /** Priority of the goal that walks a resident home. */
    public static final int HOME_GOAL_PRIORITY = 5;

    /** Walking speed of a resident on its way home. */
    public static final double HOME_GOAL_SPEED = 1.0;

    /** Ahead of everything else a mob does. */
    public static final int GRUDGE_PRIORITY = -1;

    private ResidentConstants() {}
}
