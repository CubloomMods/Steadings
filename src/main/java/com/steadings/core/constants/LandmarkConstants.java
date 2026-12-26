package com.steadings.core.constants;

/** Named values of the landmark code. */
public final class LandmarkConstants {
    /** Config folder of the landmark files. */
    public static final String LANDMARKS_FOLDER = "landmarks";

    /** Config folder of the structure templates. */
    public static final String TEMPLATES_FOLDER = "templates";

    /** File ending of landmark files and loot tables. */
    public static final String JSON_EXTENSION = ".json";

    /** Spacing in chunks when a landmark file gives none. */
    public static final int DEFAULT_SPACING = 32;

    /** Separation in chunks when a landmark file gives none. */
    public static final int DEFAULT_SEPARATION = 8;

    /** Largest spacing or separation in chunks. */
    public static final int MAX_SPACING = 4096;

    /** Largest distance a landmark may be moved up or down. */
    public static final int MAX_Y_OFFSET = 2000;

    /** Longest respawn time. */
    public static final int MAX_RESPAWN_SECONDS = 31_536_000; // a year

    /** Smallest home radius in blocks. */
    public static final int MIN_HOME_RADIUS = 4;

    /** Largest home radius in blocks. */
    public static final int MAX_HOME_RADIUS = 128;

    /** Widest exclusion zone in chunks. */
    public static final int MAX_EXCLUSION_CHUNKS = 16; // Minecraft's limit

    /** Largest weight of a variant. */
    public static final int MAX_WEIGHT = 10_000;

    /** How uneven the ground may be when a landmark file does not say. */
    public static final int DEFAULT_MAX_HEIGHT_DIFFERENCE = 10;

    /** Largest height difference a landmark file may allow. */
    public static final int MAX_HEIGHT_DIFFERENCE = 384;

    /** Least distance in chunks to another landmark when a file does not say. */
    public static final int DEFAULT_MIN_DISTANCE = 4;

    /** Largest minimum distance in chunks. Each chunk more widens the search for neighbours. */
    public static final int MAX_MIN_DISTANCE =
            16; // each chunk more widens the search for neighbours

    /** Config folder of the creator's loot tables. */
    public static final String LOOT_TABLES_FOLDER = "loot_tables";

    /** The height difference that means the ground is not checked. */
    public static final int ANY_TERRAIN = -1;

    /** File ending of structure templates. */
    public static final String TEMPLATE_EXTENSION = ".nbt";

    /** Most memory reading one template may take. */
    public static final long MAX_NBT_BYTES = 256L * 1024 * 1024;

    /**
     * A structure reaches the chunks within 8 of its start; a centred template this wide stays
     * inside them.
     */
    public static final int MAX_WIDTH = 240;

    /** The tallest a world can be, so the tallest a template can be. */
    public static final int MAX_HEIGHT = 384;

    /** The block a position holds when its template lists none there. */
    public static final String AIR = "minecraft:air";

    private LandmarkConstants() {}
}
