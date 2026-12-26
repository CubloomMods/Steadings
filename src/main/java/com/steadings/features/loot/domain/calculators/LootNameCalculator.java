package com.steadings.features.loot.domain.calculators;

import static com.steadings.core.constants.Constants.Loot.LOOT_NAME;

/** The names a landmark file gives its loot entries. */
public final class LootNameCalculator {

    /** Only static methods. */
    private LootNameCalculator() {}

    /** Whether a name may name a loot entry. */
    public static boolean validName(String name) {
        return name != null && LOOT_NAME.matcher(name).matches();
    }
}
