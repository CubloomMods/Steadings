package com.steadings.features.reaction.domain.entities;

import java.util.Set;

/** The residents an action is for. */
public record TargetsEntity(
        /** Slot names. */
        Set<String> slots,
        /** Every resident of the landmark. */
        boolean all,
        /** The resident the event happened to. */
        boolean self) {
    public TargetsEntity {
        slots = Set.copyOf(slots);
    }
}
