package com.steadings.features.generation.integration;

import com.steadings.core.constants.Enums.GenerationRefusal;

/** Why it would not. */
record GenerationRefused(GenerationRefusal reason) implements GenerationAttempt {}
