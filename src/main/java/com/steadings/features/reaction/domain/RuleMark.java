package com.steadings.features.reaction.domain;

import java.util.Optional;
import java.util.UUID;

/** One rule, for one player or, without one, for the whole landmark. */
public record RuleMark(String rule, Optional<UUID> player) {}
