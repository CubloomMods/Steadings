package com.steadings.features.landmark.domain.entities;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** What checking a landmark's installed templates found. */
public record TemplateReportEntity(
        /** Why the landmark cannot generate. */
        List<String> fatal,
        /** What will not work as written. */
        List<String> warnings,
        /** Block ids at each loot name's positions. */
        Map<String, Set<String>> containers) {
    public TemplateReportEntity {
        fatal = List.copyOf(fatal);
        warnings = List.copyOf(warnings);
        containers = Map.copyOf(containers);
    }
}
