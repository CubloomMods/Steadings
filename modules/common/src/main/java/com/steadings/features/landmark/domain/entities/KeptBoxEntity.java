package com.steadings.features.landmark.domain.entities;

import com.steadings.core.constants.Enums.KeepOut;

/** One box of a landmark, with what that landmark keeps out of it. */
public record KeptBoxEntity(BlockAreaEntity box, KeepOutEntity keepOut) {
    /** Whether an area would reach the box, or come too close, with something kept out. */
    public boolean refuses(BlockAreaEntity area, KeepOut kind) {
        return keepOut.keeps(kind)
                && area.reaches(
                        box.minX(),
                        box.minY(),
                        box.minZ(),
                        box.maxX(),
                        box.maxY(),
                        box.maxZ(),
                        keepOut.marginOf(kind));
    }
}
