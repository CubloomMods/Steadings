package com.steadings.features.reaction.domain.entities;

import java.util.Optional;

/** Sends residents after the responsible player. */
public record AttackActionEntity(
        /** The residents that attack. */
        TargetsEntity who,
        /** How long it lasts; empty for good. */
        Optional<Integer> seconds,
        /** Whether a lasting chase may leave the home radius. */
        boolean ignoreHome)
        implements ActionEntity {}
