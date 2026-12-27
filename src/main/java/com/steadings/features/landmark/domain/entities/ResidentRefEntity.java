package com.steadings.features.landmark.domain.entities;

import com.steadings.shared.domain.entities.PointEntity;
import java.util.UUID;

/** The resident something happened to. */
public record ResidentRefEntity(
        /** The slot's name, which several positions may share. */
        String slot,
        /** What tells this slot from the others. */
        PointEntity position,
        /** Who stood in the slot when this happened. */
        UUID entity) {}
