package com.steadings.features.landmark.game.dtos;

/** What one landmark would do in one chunk, were there no other landmarks. */
public sealed interface GenerationAttemptDto permits SiteGenerationDto, RefusedGenerationDto {}
