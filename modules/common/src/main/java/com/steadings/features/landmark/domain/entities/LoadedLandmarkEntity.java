package com.steadings.features.landmark.domain.entities;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * An enabled landmark together with the bytes of its variants' templates, as they were when the
 * snapshot was taken.
 *
 * @param containers block ids at each loot name's positions in the template files in their names
 */
public record LoadedLandmarkEntity(
        LandmarkEntity landmark,
        Map<String, byte[]> templates,
        Map<String, Set<String>> containers) {
    public LoadedLandmarkEntity {
        templates = copy(templates);
        containers =
                containers.entrySet().stream()
                        .collect(
                                Collectors.toUnmodifiableMap(
                                        Map.Entry::getKey, entry -> Set.copyOf(entry.getValue())));
    }

    /** A copy of the template files' bytes, by file name. */
    @Override
    public Map<String, byte[]> templates() {
        return copy(templates);
    }

    /** Copies the templates and their bytes. */
    private static Map<String, byte[]> copy(Map<String, byte[]> templates) {
        return templates.entrySet().stream()
                .collect(
                        Collectors.toUnmodifiableMap(
                                Map.Entry::getKey, entry -> entry.getValue().clone()));
    }
}
