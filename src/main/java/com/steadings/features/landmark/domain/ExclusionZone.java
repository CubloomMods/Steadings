package com.steadings.features.landmark.domain;

/**
 * Minecraft's own exclusion zone: no landmark where the other structure set could start within this
 * many chunks.
 */
public record ExclusionZone(String otherSet, int chunkCount) {}
