package com.steadings.core.constants;

import static com.steadings.core.constants.ModConstants.RESOURCE_ID;

import java.util.Set;
import java.util.regex.Pattern;

/** Named values of the anchor code. */
public final class AnchorConstants {
    /** How near, in blocks, a player must be for an anchor's particles and ambient sound. */
    public static final double AMBIENCE_NEAR = 16;

    /** Minecraft picks 667 of the blocks within 16 every tick, and 667 of those within 32. */
    public static final float AMBIENCE_CHANCE = 0.021F;

    /** The hardness that means a block cannot be mined. */
    public static final float UNBREAKABLE = -1.0F;

    /** Highest hardness a landmark file may ask for. */
    public static final float MAX_HARDNESS = 1000.0F;

    /** Highest blast resistance a landmark file may ask for. */
    public static final float MAX_BLAST_RESISTANCE = 3_600_000.0F; // bedrock's

    /** Brightest light an anchor may give off. */
    public static final int MAX_LIGHT = 15;

    /** Most damage one face of an anchor may do. */
    public static final float MAX_CONTACT_DAMAGE = 100.0F;

    /** Deepest an entity may sink into an anchor, in sixteenths of a block. */
    public static final int MAX_SINK = 16;

    /** Planks', for an anchor told to burn whose block would not. */
    public static final int PLANK_FLAMMABILITY = 20;

    /** Fire spread speed of planks, for an anchor told to burn whose block would not. */
    public static final int PLANK_SPREAD_SPEED = 5;

    /** How far off a face still counts as touching it. */
    public static final double TOUCH_REACH = 0.01;

    /** Smallest overlap that counts, so that rounding errors do not. */
    public static final double TOUCH_EPSILON = 1.0E-6;

    /** How many particles are shown at a time. */
    public static final int PARTICLES = 4;

    /** One in this many times plays the ambient sound, which makes it a few seconds apart. */
    public static final int SOUND_CHANCE = 3;

    /** Blast resistance from which a block counts as one players may be unable to destroy. */
    public static final float OBSIDIAN_RESISTANCE = 1200.0F;

    /** How long a fire face sets something alight. */
    public static final float FIRE_SECONDS = 3.0F;

    /** How long a lava face sets something alight. */
    public static final float LAVA_SECONDS = 15.0F;

    /** How long a wither face's effect lasts. */
    public static final int WITHER_TICKS = 60;

    /** Longest a face may set something alight or wither it, in seconds. */
    public static final float MAX_EFFECT_SECONDS = 60.0F;

    /** Furthest a landmark file may let an anchor be seen and heard. */
    public static final float MAX_AMBIENCE_RANGE = 64.0F;

    /** Most often a landmark file may ask for particles and sounds, compared with the usual. */
    public static final float MAX_AMBIENCE_RATE = 10.0F;

    /** The "block" value that makes the block the template already has there the anchor. */
    public static final String KEEP_BLOCK = "keep";

    /** The fields of a landmark file's "anchor" object. */
    public static final Set<String> ANCHOR_FIELDS =
            Set.of(
                    "block",
                    "hardness",
                    "blastResistance",
                    "tool",
                    "light",
                    "soundsLike",
                    "ambientSound",
                    "particle",
                    "contact",
                    "sink",
                    "drops",
                    "flammable",
                    "quicksand",
                    "ambienceRange",
                    "ambienceRate",
                    // Where it goes is the landmark's to read, not a setting of the block.
                    "at");

    /** A block id, with or without its properties in brackets. */
    public static final Pattern BLOCK_STATE =
            Pattern.compile(
                    RESOURCE_ID.pattern()
                            + "(\\[[a-z0-9_]+=[a-z0-9_]+(,[a-z0-9_]+=[a-z0-9_]+)*])?");

    /** No instances: only static members. */
    private AnchorConstants() {}
}
