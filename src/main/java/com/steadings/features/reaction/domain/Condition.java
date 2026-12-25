package com.steadings.features.reaction.domain;

import java.util.Optional;

/**
 * What must hold for a rule to fire.
 *
 * @param atLeast least standing the responsible player needs
 * @param atMost most standing the responsible player may have
 * @param destroyed whether the landmark had to be destroyed already when the event was noticed
 */
public record Condition(
        Optional<Integer> atLeast, Optional<Integer> atMost, Optional<Boolean> destroyed) {
    /** A condition that always holds. */
    public static final Condition NONE =
            new Condition(Optional.empty(), Optional.empty(), Optional.empty());

    /** Whether there is a standing to ask about, which takes a player. */
    public boolean asksStanding() {
        return atLeast.isPresent() || atMost.isPresent();
    }

    /** Whether the standing and the landmark's state satisfy every part of the condition. */
    public boolean holds(int standing, boolean afterDestruction) {
        return atLeast.map(least -> standing >= least).orElse(true)
                && atMost.map(most -> standing <= most).orElse(true)
                && destroyed.map(wanted -> wanted == afterDestruction).orElse(true);
    }
}
