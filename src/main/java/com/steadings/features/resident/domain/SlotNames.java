package com.steadings.features.resident.domain;

import static com.steadings.core.constants.Constants.Resident.SLOT_NAME;

/** The names a landmark file gives its resident slots. */
public final class SlotNames {

    /** Only static methods. */
    private SlotNames() {}

    /** Whether a name may name a resident slot. */
    public static boolean validSlot(String slot) {
        return slot != null && SLOT_NAME.matcher(slot).matches();
    }
}
