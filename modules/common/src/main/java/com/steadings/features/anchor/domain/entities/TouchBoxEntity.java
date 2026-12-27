package com.steadings.features.anchor.domain.entities;

/** A box by its corners, x then y then z. */
public record TouchBoxEntity(
        double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {}
