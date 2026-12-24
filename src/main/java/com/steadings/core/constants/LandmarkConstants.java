package com.steadings.core.constants;

/** Named values of the landmark code. */
public final class LandmarkConstants {
    public static final String LANDMARKS_FOLDER = "landmarks";
    public static final String TEMPLATES_FOLDER = "templates";
    public static final String JSON_EXTENSION = ".json";
    public static final int DEFAULT_SPACING = 32;
    public static final int DEFAULT_SEPARATION = 8;
    public static final int MAX_SPACING = 4096;
    public static final int MAX_Y_OFFSET = 2000;
    public static final int MAX_RESPAWN_SECONDS = 31_536_000; // a year
    public static final int MIN_HOME_RADIUS = 4;
    public static final int MAX_HOME_RADIUS = 128;
    public static final int MAX_EXCLUSION_CHUNKS = 16; // Minecraft's limit
    public static final int MAX_WEIGHT = 10_000;
    public static final int DEFAULT_MAX_HEIGHT_DIFFERENCE = 10;
    public static final int MAX_HEIGHT_DIFFERENCE = 384;
    public static final int DEFAULT_MIN_DISTANCE = 4;
    public static final int MAX_MIN_DISTANCE =
            16; // each chunk more widens the search for neighbours
    public static final String LOOT_TABLES_FOLDER = "loot_tables";
    public static final int ANY_TERRAIN = -1;
    public static final String TEMPLATE_EXTENSION = ".nbt";
    public static final long MAX_NBT_BYTES = 256L * 1024 * 1024;

    /**
     * A structure reaches the chunks within 8 of its start; a centred template this wide stays
     * inside them.
     */
    public static final int MAX_WIDTH = 240;

    public static final String ANCHOR = "steadings:anchor";

    private LandmarkConstants() {}
}
