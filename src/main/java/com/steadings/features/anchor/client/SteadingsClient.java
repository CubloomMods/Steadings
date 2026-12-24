package com.steadings.features.anchor.client;

import static com.steadings.core.constants.ModConstants.MOD_ID;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/** The mod's client side, never loaded on a dedicated server. */
@Mod(value = MOD_ID, dist = Dist.CLIENT)
public final class SteadingsClient {
    /** Registers the client-only parts of the mod. */
    public SteadingsClient() {
        RealAmbience.register();
    }
}
