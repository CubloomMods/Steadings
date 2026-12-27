package com.steadings.features.tools.data.datasources;

import static com.steadings.core.constants.Constants.Locate.DEFAULT_RADIUS;
import static com.steadings.core.constants.Constants.Locate.DEFAULT_TICK_MILLIS;
import static com.steadings.core.constants.Constants.Locate.MAX_RADIUS;
import static com.steadings.core.constants.Constants.Locate.MAX_TICK_MILLIS;
import static com.steadings.core.constants.Constants.Locate.RADIUS_SETTING;
import static com.steadings.core.constants.Constants.Locate.TICK_SETTING;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The server's locate settings, from {@code steadings-server.toml}. */
public final class LocateConfigDataSource {
    /** The file's settings, as NeoForge registers them. */
    private final ModConfigSpec spec;

    /** How far a player's search reaches, in blocks. */
    private final ModConfigSpec.IntValue radius;

    /** The most time searches take of one tick, in milliseconds. */
    private final ModConfigSpec.IntValue tickMillis;

    /** Describes the settings; their values can be read once NeoForge has loaded the file. */
    public LocateConfigDataSource() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        radius =
                builder.comment(
                                "How far /steadings locate looks for a player, in blocks.",
                                "It never looks further than /locate does.")
                        .defineInRange(RADIUS_SETTING, DEFAULT_RADIUS, 1, MAX_RADIUS);
        tickMillis =
                builder.comment(
                                "The most time players' searches take of one server tick, in"
                                        + " milliseconds.",
                                "More finishes them sooner and can make the server lag.")
                        .defineInRange(TICK_SETTING, DEFAULT_TICK_MILLIS, 1, MAX_TICK_MILLIS);
        spec = builder.build();
    }

    /** The settings to register. */
    public ModConfigSpec spec() {
        return spec;
    }

    /** How far a player's search reaches now, in blocks. */
    public int radius() {
        return radius.getAsInt();
    }

    /** The most time searches take of one tick now, in milliseconds. */
    public int tickMillis() {
        return tickMillis.getAsInt();
    }
}
