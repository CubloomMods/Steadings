package com.steadings.features.resident.domain;

import java.util.regex.Pattern;

/** The names a landmark file gives its resident slots. */
public final class SlotNames {
    /** What a resident slot may be called. */
    private static final Pattern SLOT = Pattern.compile("[a-z0-9_]+");

    /** Only static methods. */
    private SlotNames() {}

    /** Whether a name may name a resident slot. */
    public static boolean validSlot(String slot) {
        return slot != null && SLOT.matcher(slot).matches();
    }
}
