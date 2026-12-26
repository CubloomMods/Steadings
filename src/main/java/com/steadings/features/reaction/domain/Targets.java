package com.steadings.features.reaction.domain;

import java.util.Set;

/** The residents an action is for. */
public record Targets(
        /** Slot names. */
        Set<String> slots,
        /** Every resident of the landmark. */
        boolean all,
        /** The resident the event happened to. */
        boolean self) {
    public Targets {
        slots = Set.copyOf(slots);
    }
}
