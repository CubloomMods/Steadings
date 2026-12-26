package com.steadings.core.constants;

import static com.steadings.core.constants.ModConstants.MOD_ID;

import java.util.Set;
import java.util.regex.Pattern;

/** Named values of the resident code. */
public final class ResidentConstants {
    /** The end time of a grudge that never ends. */
    public static final long FOREVER = -1;

    /** The due time of a slot that waits for nothing. */
    public static final long NOTHING_DUE = -1;

    /** The range a grudge chase covers at least, however short the mob's follow range. */
    public static final double LEAST_RANGE = 16;

    /** How near in blocks a player must be for a resident to flee. */
    public static final double FLEE_NEAR = 16;

    /** How far sideways a fleeing resident looks for a place to go. */
    public static final int FLEE_AWAY = 16;

    /** How far up or down a fleeing resident looks for a place to go. */
    public static final int FLEE_AWAY_HEIGHT = 7;

    /** How many places a fleeing resident tries before it picks the one that gets it furthest. */
    public static final int FLEE_TRIES = 8;

    /** Ticks after which a fleeing resident that has not moved picks another place. */
    public static final int FLEE_STUCK_TICKS = 20;

    /** Blocks a fleeing resident has to move within that time. */
    public static final double FLEE_STUCK_DISTANCE = 1.0;

    /** Least ticks between two such choices, since each one tries several paths. */
    public static final int FLEE_PICK_TICKS = 10;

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

    /** Slowest speed a landmark file may give a resident. */
    public static final double MIN_SPEED = 0.1;

    /** Fastest speed a landmark file may give a resident. */
    public static final double MAX_SPEED = 3.0;

    /** Widest chase or flee distance a landmark file may give. */
    public static final int MAX_RANGE = 128;

    /**
     * Entity data that decides identity, placement or lifetime: the landmark sets these, a
     * resident's nbt never does.
     */
    public static final Set<String> PROTECTED_NBT_KEYS =
            Set.of(
                    "id",
                    "UUID",
                    "Pos",
                    "Motion",
                    "Rotation",
                    "OnGround",
                    "Passengers",
                    "PersistenceRequired",
                    "Leash",
                    "leash");

    /** What a resident slot may be called. */
    public static final Pattern SLOT_NAME = Pattern.compile("[a-z0-9_]+");

    /** No instances: only static members. */
    private ResidentConstants() {}
}
