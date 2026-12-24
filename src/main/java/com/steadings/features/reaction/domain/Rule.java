package com.steadings.features.reaction.domain;

import com.steadings.core.constants.Enums.Scope;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * One reaction of a landmark to a kind of event.
 *
 * @param of slots the event must have happened to; empty for any
 * @param once fires only once, for each player or for the landmark
 * @param cooldownSeconds least time between two firings; 0 for none
 * @param cooldownPer who shares that time
 * @param repeatable the creator's word that its commands may run again and again
 * @param then what it does, in order
 */
public record Rule(
        Set<String> of,
        Condition condition,
        Optional<Scope> once,
        int cooldownSeconds,
        Scope cooldownPer,
        boolean repeatable,
        List<Action> then) {
    public Rule {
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
