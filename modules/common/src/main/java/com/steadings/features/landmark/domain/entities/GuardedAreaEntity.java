package com.steadings.features.landmark.domain.entities;

import com.steadings.shared.domain.entities.PointEntity;

/** The blocks of a landmark in which no monster spawns naturally, both corners included. */
public record GuardedAreaEntity(PointEntity min, PointEntity max) {
    /** A building's box, widened by a margin in every direction. */
    public static GuardedAreaEntity around(PointEntity min, PointEntity max, int margin) {
        return new GuardedAreaEntity(
                new PointEntity(min.x() - margin, min.y() - margin, min.z() - margin),
                new PointEntity(max.x() + margin, max.y() + margin, max.z() + margin));
    }

    /** Whether a block is inside. */
    public boolean contains(PointEntity block) {
        return block.x() >= min.x()
                && block.x() <= max.x()
                && block.y() >= min.y()
                && block.y() <= max.y()
                && block.z() >= min.z()
                && block.z() <= max.z();
    }
}
