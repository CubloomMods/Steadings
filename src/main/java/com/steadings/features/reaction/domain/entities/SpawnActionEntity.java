package com.steadings.features.reaction.domain.entities;

import java.util.Optional;

/** Brings new mobs to a landmark. */
public record SpawnActionEntity(
        String entity,
        Optional<String> nbt,
        /** How many arrive each time. */
        int count,
        /** How many of this action's arrivals may be alive at once in one landmark. */
        int maxAlive,
        /** The slot they arrive at; otherwise the event's resident's position, or the landmark. */
        Optional<String> at,
        /** Whether they go after the responsible player. */
        boolean attack)
        implements ActionEntity {}
