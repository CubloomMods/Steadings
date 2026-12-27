package com.steadings.features.reaction.domain.entities;

import com.steadings.core.constants.Enums.LandmarkEventKind;
import java.util.List;

/**
 * A landmark's rules, per kind of event, in the order the creator wrote them.
 *
 * @param source the JSON they were read from, which is what gets saved; empty without reactions
 * @param limits the bounds the rules work within
 */
public record ReactionsEntity(
        List<RuleEntity> attacked,
        List<RuleEntity> died,
        List<RuleEntity> destroyed,
        String source,
        LimitsEntity limits) {
    /** No rules at all. */
    public static final ReactionsEntity NONE =
            new ReactionsEntity(List.of(), List.of(), List.of(), "", LimitsEntity.USUAL);

    public ReactionsEntity {
        attacked = List.copyOf(attacked);
        died = List.copyOf(died);
        destroyed = List.copyOf(destroyed);
    }

    /** No rules, but the saved text is kept for a version that can read it. */
    public static ReactionsEntity unreadable(String source) {
        return new ReactionsEntity(List.of(), List.of(), List.of(), source, LimitsEntity.USUAL);
    }

    /** The rules of one kind of event, in the order written. */
    public List<RuleEntity> on(LandmarkEventKind kind) {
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
