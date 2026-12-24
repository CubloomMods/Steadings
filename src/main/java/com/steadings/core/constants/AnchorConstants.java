package com.steadings.core.constants;

/** Named values of the anchor code. */
public final class AnchorConstants {
    public static final double AMBIENCE_NEAR = 16;

    /** Minecraft picks 667 of the blocks within 16 every tick, and 667 of those within 32. */
    public static final float AMBIENCE_CHANCE = 0.021F;

    public static final float UNBREAKABLE = -1.0F;
    public static final float MAX_HARDNESS = 1000.0F;
    public static final float MAX_BLAST_RESISTANCE = 3_600_000.0F; // bedrock's
    public static final int MAX_LIGHT = 15;
    public static final float MAX_CONTACT_DAMAGE = 100.0F;
    public static final int MAX_SINK = 16;

    /** Planks', for an anchor told to burn whose block would not. */
    public static final int PLANK_FLAMMABILITY = 20;

    public static final int PLANK_SPREAD_SPEED = 5;

    /** How far off a face still counts as touching it. */
    public static final double TOUCH_REACH = 0.01;

    public static final double TOUCH_EPSILON = 1.0E-6;
    public static final int PARTICLES = 4;

    /** One in this many times plays the ambient sound, which makes it a few seconds apart. */
    public static final int SOUND_CHANCE = 3;

    public static final float OBSIDIAN_RESISTANCE = 1200.0F;
    public static final float FIRE_SECONDS = 3.0F;
    public static final float LAVA_SECONDS = 15.0F;
    public static final int WITHER_TICKS = 60;

    private AnchorConstants() {}
}
