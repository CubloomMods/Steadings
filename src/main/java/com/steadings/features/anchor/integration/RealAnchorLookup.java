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
    private RealAnchorLookup() {}

    /** Whether either side knows of any real anchor. */
    public static boolean anywhere() {
        return !RealSpots.SERVER.none() || !RealSpots.CLIENT.none();
    }

    /**
     * @return what its landmark asks of it, null for none there, which is found out quickly while
     *     there is none anywhere
     */
    public static AnchorSettings at(BlockGetter getter, BlockPos pos) {
        if (!anywhere()) return null;
        if (!(getter instanceof Level level)) return null;
        RealSpots spots = level.isClientSide ? RealSpots.CLIENT : RealSpots.SERVER;
        return spots.at(level.dimension(), pos.asLong());
    }
}
