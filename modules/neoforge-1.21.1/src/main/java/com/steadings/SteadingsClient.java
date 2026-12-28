package com.steadings;

import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.steadings.features.anchor.client.handlers.RealAmbienceHandler;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/** The mod's client side, never loaded on a dedicated server. */
@Mod(value = MOD_ID, dist = Dist.CLIENT)
public final class SteadingsClient {
    /** Registers the client-only parts of the mod. */
    public SteadingsClient() {
        RealAmbienceHandler.register();
    }
}
