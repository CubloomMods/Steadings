package com.steadings.features.anchor.domain;

/** A box by its corners, x then y then z. */
public record TouchBox(
        double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {}
