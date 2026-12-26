package com.steadings.features.anchor.integration;

import com.steadings.features.anchor.domain.AnchorSettings;
import com.steadings.features.anchor.domain.RealSpots;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;

/**
 * What the mixins ask: whether a real anchor they have to answer for stands at a position of a
 * world.
 */
public final class RealAnchorLookup {
    /** No instances: only static members. */
    private RealAnchorLookup() {}

    /** Whether either side knows of any real anchor. */
    public static boolean anywhere() {
        return !RealSpots.SERVER.none() || !RealSpots.CLIENT.none();
    }

    /**
     * What the anchor here is asked to be, or null for none; quick while there is no anchor
     * anywhere.
     */
    public static AnchorSettings at(BlockGetter getter, BlockPos pos) {
        if (!anywhere()) return null;
        if (!(getter instanceof Level level)) return null;
        RealSpots spots = level.isClientSide ? RealSpots.CLIENT : RealSpots.SERVER;
        return spots.at(level.dimension(), pos.asLong());
    }
}
