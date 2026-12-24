package com.steadings.features.anchor.client;

import com.steadings.Steadings;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/** The mod's client side, never loaded on a dedicated server. */
@Mod(value = Steadings.MOD_ID, dist = Dist.CLIENT)
public final class SteadingsClient {
    public SteadingsClient() {
        RealAmbience.register();
    }
}
