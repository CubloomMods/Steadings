package com.steadings.landmark;

import java.util.Optional;
import java.util.Set;

/** What a look into a template file found: the resident slots it marks, why it cannot be used, or what will not work well. */
public record TemplateCheck(Set<String> slots, Optional<String> problem, Optional<String> warning) {
    public TemplateCheck {
        slots = Set.copyOf(slots);
    }

    static TemplateCheck usable(Set<String> slots) {
        return new TemplateCheck(slots, Optional.empty(), Optional.empty());
    }

    static TemplateCheck unusable(String problem) {
        return new TemplateCheck(Set.of(), Optional.of(problem), Optional.empty());
    }

    static TemplateCheck oversized(Set<String> slots, String warning) {
        return new TemplateCheck(slots, Optional.empty(), Optional.of(warning));
    }
}
