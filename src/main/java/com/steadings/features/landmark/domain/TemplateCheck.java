package com.steadings.features.landmark.domain;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What a look into a template file found: the resident slots it marks, its marked loot containers,
 * why it cannot be used, or what will not work well.
 *
 * @param containers block ids by what follows "steadings:" in the containers' names
 */
public record TemplateCheck(
        Set<String> slots,
        Map<String, Set<String>> containers,
        Optional<String> problem,
        Optional<String> warning) {
    public TemplateCheck {
        slots = Set.copyOf(slots);
        containers =
                containers.entrySet().stream()
                        .collect(
                                Collectors.toUnmodifiableMap(
                                        Map.Entry::getKey, entry -> Set.copyOf(entry.getValue())));
    }

    public static TemplateCheck usable(Set<String> slots) {
        return usable(slots, Map.of());
    }

    public static TemplateCheck usable(Set<String> slots, Map<String, Set<String>> containers) {
        return new TemplateCheck(slots, containers, Optional.empty(), Optional.empty());
    }

    public static TemplateCheck unusable(String problem) {
        return new TemplateCheck(Set.of(), Map.of(), Optional.of(problem), Optional.empty());
    }

    public static TemplateCheck oversized(
            Set<String> slots, Map<String, Set<String>> containers, String warning) {
        return new TemplateCheck(slots, containers, Optional.empty(), Optional.of(warning));
    }
}
