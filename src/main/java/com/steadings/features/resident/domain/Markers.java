package com.steadings.features.resident.domain;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * A structure marks a resident slot with a structure block in DATA mode whose metadata is
 * "steadings:<slot>".
 */
public final class Markers {
    public static final String PREFIX = "steadings:";
    private static final Pattern SLOT = Pattern.compile("[a-z0-9_]+");

    private Markers() {}

    public static boolean validSlot(String slot) {
        return slot != null && SLOT.matcher(slot).matches();
    }

    /** The slot a marker names, or empty when the metadata is not a Steadings marker. */
    public static Optional<String> slotOf(String metadata) {
        if (metadata == null || !metadata.startsWith(PREFIX)) return Optional.empty();
        String slot = metadata.substring(PREFIX.length());
        return validSlot(slot) ? Optional.of(slot) : Optional.empty();
    }
}
