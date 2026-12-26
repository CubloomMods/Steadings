package com.steadings.core.constants;

import java.util.regex.Pattern;

/** Named values of the mod code. */
public final class ModConstants {
    /** The mod's id, and the namespace of everything it adds. */
    public static final String MOD_ID = "steadings";

    /** Game ticks in one second. */
    public static final long TICKS_PER_SECOND = 20;

    /** What the ids of the mod start with. */
    public static final String ID_PREFIX = MOD_ID + ":";

    /** A namespaced id, such as "minecraft:stone". */
    public static final Pattern RESOURCE_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    /** No instances: only static members. */
    private ModConstants() {}
}
