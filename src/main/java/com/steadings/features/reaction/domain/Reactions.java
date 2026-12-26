package com.steadings.features.reaction.domain;

import com.steadings.core.constants.Enums.LandmarkEventKind;
import java.util.List;

/**
 * A landmark's rules, per kind of event, in the order the creator wrote them.
 *
 * @param source the JSON they were read from, which is what gets saved; empty without reactions
 * @param limits the bounds the rules work within
 */
public record Reactions(
        List<Rule> attacked, List<Rule> died, List<Rule> destroyed, String source, Limits limits) {
    /** No rules at all. */
    public static final Reactions NONE =
            new Reactions(List.of(), List.of(), List.of(), "", Limits.USUAL);

    public Reactions {
        attacked = List.copyOf(attacked);
        died = List.copyOf(died);
        destroyed = List.copyOf(destroyed);
    }

    /** No rules, but the saved text is kept for a version that can read it. */
    public static Reactions unreadable(String source) {
        return new Reactions(List.of(), List.of(), List.of(), source, Limits.USUAL);
    }

    /** The rules of one kind of event, in the order written. */
    public List<Rule> on(LandmarkEventKind kind) {
        return switch (kind) {
            case ATTACKED -> attacked;
            case DIED -> died;
            case DESTROYED -> destroyed;
        };
    }

    /** Whether there is no rule for any event. */
    public boolean isEmpty() {
        return attacked.isEmpty() && died.isEmpty() && destroyed.isEmpty();
    }
}
