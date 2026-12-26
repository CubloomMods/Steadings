package com.steadings.features.reaction.domain;

import java.util.Optional;

/** One thing a rule does. */
public sealed interface Action {
    /**
     * @param speaker a slot whose living resident is named as saying it
     */
    record Say(Optional<String> speaker, String text) implements Action {}

    /**
     * @param amount added to the responsible player's standing
     */
    record Favor(int amount) implements Action {}

    /**
     * @param count how many arrive each time
     * @param maxAlive how many of this action's arrivals may be alive at once in one landmark
     * @param at the slot whose position they arrive at; otherwise the event's resident's, or the
     *     landmark
     * @param attack whether they go after the responsible player
     */
    record Spawn(
            String entity,
            Optional<String> nbt,
            int count,
            int maxAlive,
            Optional<String> at,
            boolean attack)
            implements Action {}

    /** Removes residents and closes their slots for good. */
    record Leave(Targets who) implements Action {}

    /** A server command, run at a fixed permission level with no entity as its sender. */
    record Command(String command) implements Action {}

    /**
     * @param seconds how long it lasts; empty for good
     * @param ignoreHome whether the chase may leave the home radius; only for a lasting grudge
     */
    record Attack(Targets who, Optional<Integer> seconds, boolean ignoreHome) implements Action {}

    /**
     * @param seconds how long it lasts; empty for good
     */
    record Flee(Targets who, Optional<Integer> seconds) implements Action {}
}
