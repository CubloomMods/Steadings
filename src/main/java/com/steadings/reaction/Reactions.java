package com.steadings.reaction;

import com.steadings.event.LandmarkEvent;

import java.util.List;

/**
 * A landmark's rules, per kind of event, in the order the creator wrote them.
 *
 * @param source the JSON they were read from, which is what gets saved; empty without reactions
 */
public record Reactions(List<Rule> attacked, List<Rule> died, List<Rule> destroyed, String source) {
    public static final Reactions NONE = new Reactions(List.of(), List.of(), List.of(), "");

    public Reactions {
        attacked = List.copyOf(attacked);
        died = List.copyOf(died);
        destroyed = List.copyOf(destroyed);
    }

    public List<Rule> on(LandmarkEvent.Kind kind) {
        return switch (kind) {
            case ATTACKED -> attacked;
            case DIED -> died;
            case DESTROYED -> destroyed;
        };
    }

    public boolean isEmpty() {
        return attacked.isEmpty() && died.isEmpty() && destroyed.isEmpty();
    }
}
