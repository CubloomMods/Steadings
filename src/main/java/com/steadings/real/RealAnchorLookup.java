package com.steadings.real;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;

/** What the mixins ask: whether a real anchor they have to answer for stands at a position of a world. */
public final class RealAnchorLookup {
    private RealAnchorLookup() {}

    /** @return what is known of it, null for nothing, which is found out quickly while there is none anywhere */
    public static RealSpot at(BlockGetter getter, BlockPos pos) {
        if (RealSpots.SERVER.none() && RealSpots.CLIENT.none()) return null;
        if (!(getter instanceof Level level)) return null;
        RealSpots spots = level.isClientSide ? RealSpots.CLIENT : RealSpots.SERVER;
        return spots.at(level.dimension(), pos.asLong());
    }
}
