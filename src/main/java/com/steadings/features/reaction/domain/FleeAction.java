package com.steadings.features.reaction.domain;

import java.util.Optional;

/** Sends residents away from the responsible player. */
public record FleeAction(
        /** The residents that flee. */
        Targets who,
        /** How long it lasts; empty for good. */
        Optional<Integer> seconds)
        implements Action {}
