package com.steadings;

import com.steadings.features.anchor.client.handlers.RealAmbienceHandler;

/** The mod's client side, never loaded on a dedicated server. */
public final class SteadingsClient {
    /** Registers the client-only parts of the mod. */
    public SteadingsClient() {
        RealAmbienceHandler.register();
    }
}
