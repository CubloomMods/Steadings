package com.steadings.core.constants;

import static com.steadings.core.constants.ModConstants.MOD_ID;

/** Named values of the reaction code. */
public final class ReactionConstants {
    public static final int MAX_RULES = 16;
    public static final int MAX_ACTIONS = 8;
    public static final int MAX_TEXT = 256;
    public static final int MAX_COMMAND = 1000;
    public static final int MAX_FAVOR = 200;
    public static final int MAX_COUNT = 8;
    public static final int MAX_ALIVE = 16;
    public static final int MAX_SECONDS = 86_400;
    public static final int DEFAULT_SECONDS = 60;
    public static final int ATTACKED_COOLDOWN = 10;
    public static final int SPAWN_COOLDOWN = 60;
    public static final String PLAYER = "{player}";
    public static final String UUID_OF_PLAYER = "{uuid}";
    public static final int MIN_STANDING = -100;
    public static final int MAX_STANDING = 100;

    /**
     * What a command block has: enough to give, teleport and summon, not to stop the server or
     * manage players.
     */
    public static final int COMMAND_PERMISSION = 2;

    public static final String REINFORCEMENT_TAG = MOD_ID + "_reinforcement";

    /** Most reinforcements one landmark has alive, over all its rules. */
    public static final int LANDMARK_LIMIT = 32;

    public static final int SPAWN_REACH = 3;
    public static final int SPAWN_HEIGHT = 2;

    private ReactionConstants() {}
}
