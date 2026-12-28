package com.steadings.features.anchor.game.services;

import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.domain.states.RealSpotState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;

/**
 * What the mixins ask: whether a real anchor they have to answer for stands at a position of a
 * world.
 */
public final class RealAnchorService {
    /** No instances: only static members. */
    private RealAnchorService() {}

    /** Whether either side knows of any real anchor. */
    public static boolean anywhere() {
        return !RealSpotState.SERVER.none() || !RealSpotState.CLIENT.none();
    }

    /**
     * What the anchor here is asked to be, or null for none; quick while there is no anchor
     * anywhere.
     */
    public static AnchorSettingsEntity at(BlockGetter getter, BlockPos pos) {
        if (!anywhere()) return null;
        if (!(getter instanceof Level level)) return null;
        RealSpotState spots = level.isClientSide ? RealSpotState.CLIENT : RealSpotState.SERVER;
        return spots.at(level.dimension(), pos.asLong());
    }
}
