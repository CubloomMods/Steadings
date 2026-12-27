package com.steadings.features.reaction.domain.entities;

import java.util.Optional;
import java.util.UUID;

/** One rule, for one player or, without one, for the whole landmark. */
public record RuleMarkEntity(String rule, Optional<UUID> player) {}
