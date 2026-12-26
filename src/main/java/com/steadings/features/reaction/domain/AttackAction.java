package com.steadings.features.reaction.domain;

import java.util.Optional;

/**
 * @param seconds how long it lasts; empty for good
 * @param ignoreHome whether the chase may leave the home radius; only for a lasting grudge
 */
public record AttackAction(Targets who, Optional<Integer> seconds, boolean ignoreHome)
        implements Action {}
