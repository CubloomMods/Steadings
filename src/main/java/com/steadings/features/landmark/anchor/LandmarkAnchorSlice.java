package com.steadings.features.landmark.anchor;

import com.steadings.features.landmark.anchor.game.handlers.RealAnchorHandler;
import com.steadings.features.landmark.domain.repositories.LandmarkRepository;
import com.steadings.features.landmark.game.handlers.LandmarkReportHandler;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;

/** Registers the watching of the anchors that are ordinary blocks. */
public final class LandmarkAnchorSlice {
    /** Holds registrations only. */
    private LandmarkAnchorSlice() {}

    /** Listens for what happens to real anchors, and reports it to the landmark events. */
    public static void register(
            IEventBus gameBus,
            LandmarkReportHandler events,
            Function<ServerLevel, LandmarkRepository> repositories) {
        new RealAnchorHandler(events, repositories).register(gameBus);
    }
}
