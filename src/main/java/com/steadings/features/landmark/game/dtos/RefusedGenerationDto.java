package com.steadings.features.landmark.game.dtos;

import com.steadings.core.constants.Enums.GenerationRefusal;

/** Why it would not. */
public record RefusedGenerationDto(GenerationRefusal reason) implements GenerationAttemptDto {}
