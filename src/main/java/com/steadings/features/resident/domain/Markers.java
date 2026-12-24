package com.steadings.features.resident.domain;

import static com.steadings.core.constants.ResidentConstants.RESIDENT_MARKER_PREFIX;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * A structure marks a resident slot with a structure block in DATA mode whose metadata is
 * "steadings:<slot>".
 */
public final class Markers {
    private static final Pattern SLOT = Pattern.compile("[a-z0-9_]+");

    private Markers() {}

    /** Whether a name may follow the resident marker prefix. */
    public static boolean validSlot(String slot) {
        return slot != null && SLOT.matcher(slot).matches();
    }

    /** The slot a marker names, or empty when the metadata is not a Steadings marker. */
    public static Optional<String> slotOf(String metadata) {
        if (metadata == null || !metadata.startsWith(RESIDENT_MARKER_PREFIX))
            return Optional.empty();
        String slot = metadata.substring(RESIDENT_MARKER_PREFIX.length());
        return validSlot(slot) ? Optional.of(slot) : Optional.empty();
    }
}
