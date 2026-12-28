package com.steadings.features.reaction.domain.entities;

import com.steadings.core.constants.Enums.Scope;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** One reaction of a landmark to a kind of event. */
public record RuleEntity(
        /** The slots the event must have happened to; empty for any. */
        Set<String> of,
        ConditionEntity condition,
        /** Fires only once, for each player or for the landmark. */
        Optional<Scope> once,
        /** The least time between two firings; 0 for none. */
        int cooldownSeconds,
        /** Who shares that time. */
        Scope cooldownPer,
        /** The creator's word that its commands may run again and again. */
        boolean repeatable,
        /** What it does, in order. */
        List<ActionEntity> then) {
    public RuleEntity {
        of = Set.copyOf(of);
        then = List.copyOf(then);
    }

    /**
     * Whether an event of a resident of this slot, or of no resident, is one this rule listens for.
     */
    public boolean listensTo(Optional<String> slot) {
        return of.isEmpty() || slot.filter(of::contains).isPresent();
    }
}
