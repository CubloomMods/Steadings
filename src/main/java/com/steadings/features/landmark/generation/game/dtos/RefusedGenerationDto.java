package com.steadings.features.landmark.generation.game.dtos;

import com.steadings.core.constants.Enums.GenerationRefusal;

/** Why it would not. */
public record RefusedGenerationDto(GenerationRefusal reason) implements GenerationAttemptDto {}
