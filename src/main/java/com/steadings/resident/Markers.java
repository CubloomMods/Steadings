package com.steadings.resident;

import java.util.Optional;
import java.util.regex.Pattern;

/** A structure marks a resident slot with a structure block in DATA mode whose metadata is "steadings:<slot>". */
public final class Markers {
    public static final String PREFIX = "steadings:";
    private static final Pattern SLOT = Pattern.compile("[a-z0-9_]+");

    private Markers() {}

    public static boolean validSlot(String slot) {
        return slot != null && SLOT.matcher(slot).matches();
    }

    /** A key of residents.json: a slot ("trainer"), or a slot of one landmark only ("training_hall/trainer"). */
    public static boolean validKey(String key) {
        if (key == null) return false;
        int slash = key.indexOf('/');
        return slash < 0 ? validSlot(key) : validSlot(key.substring(0, slash)) && validSlot(key.substring(slash + 1));
    }

    /** The landmark a template belongs to: "training_hall" for the template "steadings:training_hall/hall" (the folder it lives in). */
    public static String landmarkOf(String templatePath) {
        if (templatePath == null) return "";
        int slash = templatePath.lastIndexOf('/');
        return slash < 0 ? templatePath : templatePath.substring(0, slash);
    }

    /** The slot a marker names, or empty when the metadata is not a Steadings marker. */
    public static Optional<String> slotOf(String metadata) {
        if (metadata == null || !metadata.startsWith(PREFIX)) return Optional.empty();
        String slot = metadata.substring(PREFIX.length());
        return validSlot(slot) ? Optional.of(slot) : Optional.empty();
    }
}
