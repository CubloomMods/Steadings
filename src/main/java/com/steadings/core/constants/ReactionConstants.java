package com.steadings.core.constants;

import static com.steadings.core.constants.ModConstants.MOD_ID;

import java.util.Set;
import java.util.regex.Pattern;

/** Named values of the reaction code. */
public final class ReactionConstants {
    /** Most rules for one event. */
    public static final int MAX_RULES = 16;

    /** Most actions in one rule. */
    public static final int MAX_ACTIONS = 8;

    /** Longest chat line of a reaction. */
    public static final int MAX_TEXT = 256;

    /** Longest command of a reaction. */
    public static final int MAX_COMMAND = 1000;

    /** Largest change of standing by one action. */
    public static final int MAX_FAVOR = 200;

    /** Most reinforcements one action brings at once. */
    public static final int MAX_COUNT = 8;

    /** Most reinforcements of one action alive at once. */
    public static final int MAX_ALIVE = 16;

    /** Longest time a reaction file may give in seconds. */
    public static final int MAX_SECONDS = 86_400;

    /** How long attack and flee last when a rule does not say. */
    public static final int DEFAULT_SECONDS = 60;

    /** Cooldown in seconds of an {@code attacked} rule that gives none. */
    public static final int ATTACKED_COOLDOWN = 10;

    /** Cooldown in seconds of a rule that spawns and gives none. */
    public static final int SPAWN_COOLDOWN = 60;

    /** The command placeholder for the player's name. */
    public static final String PLAYER = "{player}";

    /** The command placeholder for the player's UUID. */
    public static final String UUID_OF_PLAYER = "{uuid}";

    /** Lowest standing a player can have. */
    public static final int MIN_STANDING = -100;

    /** Highest standing a player can have. */
    public static final int MAX_STANDING = 100;

    /**
     * What a command block has: enough to give, teleport and summon, not to stop the server or
     * manage players.
     */
    public static final int COMMAND_PERMISSION = 2;

    /** Key under which a reinforcement keeps its landmark in its persistent data. */
    public static final String REINFORCEMENT_TAG = MOD_ID + "_reinforcement";

    /** Most reinforcements one landmark has alive, over all its rules. */
    public static final int LANDMARK_LIMIT = 32;

    /** How far sideways from the centre a reinforcement may appear. */
    public static final int SPAWN_REACH = 3;

    /** How far above or below the centre a reinforcement may appear. */
    public static final int SPAWN_HEIGHT = 2;

    /** Furthest sideways a landmark file may let reinforcements appear. */
    public static final int MAX_SPAWN_REACH = 16;

    /** Furthest up or down a landmark file may let reinforcements appear. */
    public static final int MAX_SPAWN_HEIGHT = 16;

    /** Most reinforcements a landmark file may let one landmark have alive. */
    public static final int MAX_LANDMARK_LIMIT = 128;

    /** Widest a landmark file may set the standing range, in either direction. */
    public static final int STANDING_BOUND = 10_000;

    /** Most places looked at for one reinforcement, the nearest first. */
    public static final int MAX_SPAWN_TRIES = 1024;

    /** The fields of one reaction rule. */
    public static final Set<String> RULE_FIELDS =
            Set.of("of", "if", "once", "cooldownSeconds", "cooldownPer", "repeatable", "then");

    /** The fields of a rule's "if". */
    public static final Set<String> CONDITION_FIELDS = Set.of("standing", "destroyed");

    /** The fields of a standing condition. */
    public static final Set<String> STANDING_FIELDS = Set.of("atLeast", "atMost");

    /** The placeholders a reaction command may hold. */
    public static final Pattern COMMAND_PLACEHOLDER =
            Pattern.compile("\\{(player|uuid|x|y|z|dimension)}");

    /** A player name that is safe to put into a command. */
    public static final Pattern SAFE_PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    /** No instances: only static members. */
    private ReactionConstants() {}
}
