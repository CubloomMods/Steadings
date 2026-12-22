package com.steadings;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Mod entry point. */
@Mod(Steadings.MOD_ID)
public final class Steadings {
    public static final String MOD_ID = "steadings";
    public static final Logger LOG = LoggerFactory.getLogger("Steadings");

    public Steadings(IEventBus modBus) {
    }
}
