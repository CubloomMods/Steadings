package com.steadings.features.landmark.domain;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What checking a landmark's installed templates found.
 *
 * @param fatal why the landmark cannot generate
 * @param warnings what will not work as written
 * @param containers block ids at each loot name's positions
 */
public record TemplateReport(
        List<String> fatal, List<String> warnings, Map<String, Set<String>> containers) {
    public TemplateReport {
        fatal = List.copyOf(fatal);
        warnings = List.copyOf(warnings);
        containers = Map.copyOf(containers);
    }
}
