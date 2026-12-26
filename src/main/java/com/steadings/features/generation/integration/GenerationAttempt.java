package com.steadings.features.generation.integration;

/** What one landmark would do in one chunk, were there no other landmarks. */
sealed interface GenerationAttempt permits GenerationSite, GenerationRefused {}
