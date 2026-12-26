package com.steadings.features.reaction.domain;

import java.util.Optional;

/**
 * @param seconds how long it lasts; empty for good
 */
public record FleeAction(Targets who, Optional<Integer> seconds) implements Action {}
