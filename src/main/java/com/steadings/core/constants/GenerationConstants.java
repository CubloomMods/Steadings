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

    private GenerationConstants() {}
}
