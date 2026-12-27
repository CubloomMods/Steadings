package com.steadings.features.tools.domain.entities;

import com.steadings.core.constants.Enums.GenerationRefusal;
import java.util.Optional;

/** How long one possible spot took to check, and why it was refused when it was. */
public record TimedSpotEntity(long nanos, Optional<GenerationRefusal> refusal) {}
