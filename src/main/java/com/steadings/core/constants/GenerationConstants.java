package com.steadings.core.constants;

/** Named values of the generation code. */
public final class GenerationConstants {
    /** About how many blocks lie between two ground samples. */
    public static final int SAMPLE_STEP = 8;

    /** Most ground samples along one side of a building. */
    public static final int MAX_SAMPLES_PER_SIDE = 5;

    /** Tells the random draw for the variant apart from the other draws. */
    public static final int VARIANT = 1;

    /** Tells the random draw for the rotation apart from the other draws. */
    public static final int ROTATION = 2;

    /** Tells the random draw for spacing priority apart from the other draws. */
    public static final int PRIORITY = 3;

    /** How many ways a building can be turned. */
    public static final int ROTATIONS = 4;

    /** Most ground heights remembered for one dimension, about ten megabytes of them. */
    public static final int MAX_KNOWN_HEIGHTS = 1 << 17;

    /** The width and length of the box Minecraft's lake feature works in. */
    public static final int LAKE_WIDTH = 16;

    /** The height of that box. */
    public static final int LAKE_HEIGHT = 8;

    /** How far that box starts below the place the lake is asked at. */
    public static final int LAKE_BELOW = 4;

    /** Blocks kept between a lake's box and a landmark, as lava sets nearby wood on fire. */
    public static final int LAKE_MARGIN = 2;

    /** The widest margin a landmark file may ask lakes to keep. */
    public static final int MAX_LAKE_MARGIN = 16;

    /** No instances: only static members. */
    private GenerationConstants() {}
}
