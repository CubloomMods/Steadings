package com.steadings.features.loot;

import java.util.regex.Pattern;

/** The names a landmark file gives its loot entries. */
public final class LootNames {
    /** What a loot entry may be called. */
    private static final Pattern NAME = Pattern.compile("[a-z0-9_]+");

    /** Only static methods. */
    private LootNames() {}

    /** Whether a name may name a loot entry. */
    public static boolean validName(String name) {
        return name != null && NAME.matcher(name).matches();
    }
}
