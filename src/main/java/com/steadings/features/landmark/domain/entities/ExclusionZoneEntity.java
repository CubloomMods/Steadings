package com.steadings.features.landmark.domain.entities;

/**
 * Minecraft's own exclusion zone: no landmark where the other structure set could start within this
 * many chunks.
 */
public record ExclusionZoneEntity(String otherSet, int chunkCount) {}
