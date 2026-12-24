package com.steadings.core.constants;

/** Named values of the loot code. */
public final class LootConstants {
    /** Where a block entity keeps a custom name. */
    public static final String CONTAINER_NAME_KEY = "CustomName";

    /** Where a block entity keeps its components. */
    public static final String COMPONENTS_KEY = "components";

    /** The component that holds a custom name. */
    public static final String CUSTOM_NAME_COMPONENT = "minecraft:custom_name";

    /** What a container's name starts with to mark it for loot. */
    public static final String LOOT_MARKER_PREFIX = "steadings:";

    /** What the id of a creator's own loot table starts with. */
    public static final String LOCAL_LOOT_PREFIX = "steadings:";

    private LootConstants() {}
}
