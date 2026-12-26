package com.steadings.features.reaction.domain;

import java.util.Optional;

/** Sends residents after the responsible player. */
public record AttackAction(
        /** The residents that attack. */
        Targets who,
        /** How long it lasts; empty for good. */
        Optional<Integer> seconds,
        /** Whether a lasting chase may leave the home radius. */
        boolean ignoreHome)
        implements Action {}
