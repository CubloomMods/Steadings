package com.steadings.features.world.domain;

import com.steadings.shared.Point;
import java.util.UUID;

/** The resident something happened to. */
public record ResidentRef(
        /** The slot's name, which several positions may share. */
        String slot,
        /** What tells this slot from the others. */
        Point position,
        /** Who stood in the slot when this happened. */
        UUID entity) {}
