package com.steadings.features.loot;

import static com.steadings.core.constants.Constants.Loot.LOOT_NAME;

/** The names a landmark file gives its loot entries. */
public final class LootNames {

    /** Only static methods. */
    private LootNames() {}

    /** Whether a name may name a loot entry. */
    public static boolean validName(String name) {
        return name != null && LOOT_NAME.matcher(name).matches();
    }
}
