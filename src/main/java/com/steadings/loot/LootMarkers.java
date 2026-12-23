package com.steadings.loot;

import java.util.regex.Pattern;

/** A structure marks a loot container by naming it "steadings:<name>". */
public final class LootMarkers {
    public static final String PREFIX = "steadings:";
    private static final Pattern NAME = Pattern.compile("[a-z0-9_]+");

    private LootMarkers() {}

    public static boolean validName(String name) {
        return name != null && NAME.matcher(name).matches();
    }
}
