package com.steadings.features.landmark.domain;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * An enabled landmark together with the bytes of its variants' templates, as they were when the
 * snapshot was taken.
 *
 * @param containers block ids of the marked containers in any variant, by what follows "steadings:"
 *     in their names
 */
public record LoadedLandmark(
        Landmark landmark, Map<String, byte[]> templates, Map<String, Set<String>> containers) {
    public LoadedLandmark {
        templates = copy(templates);
        containers =
                containers.entrySet().stream()
                        .collect(
                                Collectors.toUnmodifiableMap(
                                        Map.Entry::getKey, entry -> Set.copyOf(entry.getValue())));
    }

    /**
     * @return the bytes by template file name
     */
    @Override
    public Map<String, byte[]> templates() {
        return copy(templates);
    }

    private static Map<String, byte[]> copy(Map<String, byte[]> templates) {
        return templates.entrySet().stream()
                .collect(
                        Collectors.toUnmodifiableMap(
                                Map.Entry::getKey, entry -> entry.getValue().clone()));
    }
}
