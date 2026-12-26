package com.steadings.features.reaction.domain;

import java.util.Optional;

/**
 * @param count how many arrive each time
 * @param maxAlive how many of this action's arrivals may be alive at once in one landmark
 * @param at the slot whose position they arrive at; otherwise the event's resident's, or the
 *     landmark
 * @param attack whether they go after the responsible player
 */
public record SpawnAction(
        String entity,
        Optional<String> nbt,
        int count,
        int maxAlive,
        Optional<String> at,
        boolean attack)
        implements Action {}
