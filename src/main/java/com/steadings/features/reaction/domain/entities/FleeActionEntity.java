package com.steadings.features.reaction.domain.entities;

import java.util.Optional;

/** Sends residents away from the responsible player. */
public record FleeActionEntity(
        /** The residents that flee. */
        TargetsEntity who,
        /** How long it lasts; empty for good. */
        Optional<Integer> seconds)
        implements ActionEntity {}
