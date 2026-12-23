package com.steadings.landmark;

import java.util.Optional;
import java.util.Set;

/** What a look into a template file found: the resident slots it marks, or why it cannot be used. */
public record TemplateCheck(Set<String> slots, Optional<String> problem) {
    public TemplateCheck {
        slots = Set.copyOf(slots);
    }

    static TemplateCheck usable(Set<String> slots) {
        return new TemplateCheck(slots, Optional.empty());
    }

    static TemplateCheck unusable(String problem) {
        return new TemplateCheck(Set.of(), Optional.of(problem));
    }
}
