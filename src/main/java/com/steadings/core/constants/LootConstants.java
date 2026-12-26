package com.steadings.core.constants;

import static com.steadings.core.constants.ModConstants.ID_PREFIX;

import java.util.regex.Pattern;

/** Named values of the loot code. */
public final class LootConstants {
    /** What the id of a creator's own loot table starts with. */
    public static final String LOCAL_LOOT_PREFIX = ID_PREFIX;

    /** What a loot entry may be called. */
    public static final Pattern LOOT_NAME = Pattern.compile("[a-z0-9_]+");

    /** No instances: only static members. */
    private LootConstants() {}
}
