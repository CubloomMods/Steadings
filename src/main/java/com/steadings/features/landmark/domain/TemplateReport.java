package com.steadings.features.landmark.domain;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** What checking a landmark's installed templates found. */
public record TemplateReport(
        /** Why the landmark cannot generate. */
        List<String> fatal,
        /** What will not work as written. */
        List<String> warnings,
        /** Block ids at each loot name's positions. */
        Map<String, Set<String>> containers) {
    public TemplateReport {
        fatal = List.copyOf(fatal);
        warnings = List.copyOf(warnings);
        containers = Map.copyOf(containers);
    }
}
