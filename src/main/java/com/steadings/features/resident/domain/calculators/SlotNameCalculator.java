package com.steadings.features.resident.domain.calculators;

import static com.steadings.core.constants.Constants.Resident.SLOT_NAME;

/** The names a landmark file gives its resident slots. */
public final class SlotNameCalculator {

    /** Only static methods. */
    private SlotNameCalculator() {}

    /** Whether a name may name a resident slot. */
    public static boolean validSlot(String slot) {
        return slot != null && SLOT_NAME.matcher(slot).matches();
    }
}
