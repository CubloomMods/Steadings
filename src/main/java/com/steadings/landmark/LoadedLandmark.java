package com.steadings.landmark;

import java.util.Map;
import java.util.stream.Collectors;

/** An enabled landmark together with the bytes of its variants' templates, as they were when the snapshot was taken. */
public record LoadedLandmark(Landmark landmark, Map<String, byte[]> templates) {
    public LoadedLandmark {
        templates = copy(templates);
    }

    /** @return the bytes by template file name */
    @Override
    public Map<String, byte[]> templates() {
        return copy(templates);
    }

    private static Map<String, byte[]> copy(Map<String, byte[]> templates) {
        return templates.entrySet().stream().collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> entry.getValue().clone()));
    }
}
