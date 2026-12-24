package com.steadings.core.constants;

import static com.steadings.core.constants.ModConstants.MOD_ID;

/** Named values of the instance code. */
public final class InstanceConstants {
    /** Name of the saved data file that holds a dimension's landmarks. Changing it loses them. */
    public static final String SAVED_DATA_NAME = MOD_ID + "_landmarks";

    /**
     * How many ticks in a row a falling entity has to be missing from where it would be found
     * before it is given up.
     */
    public static final int TICKS_TO_GIVE_UP = 20;

    /** How far outside its block an entity counts as touching it. */
    public static final double ANCHOR_TOUCH_MARGIN = 0.01;

    /**
     * How long after its support was taken an anchor's loss is still that player's doing; sand
     * starts to fall at once.
     */
    public static final long UNDERMINED_TICKS = 20;

    /** The ending of concrete powder block ids. */
    public static final String POWDER = "_powder";

    private InstanceConstants() {}
}
