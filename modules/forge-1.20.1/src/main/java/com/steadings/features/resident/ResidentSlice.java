package com.steadings.features.resident;

import com.steadings.features.landmark.domain.repositories.LandmarkRepository;
import com.steadings.features.landmark.game.handlers.LandmarkReportHandler;
import com.steadings.features.resident.game.handlers.ResidentLifecycleHandler;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.eventbus.api.IEventBus;

/** Registers the spawning of residents and how they behave. */
public final class ResidentSlice {
    /** Fills resident slots and follows who holds them. */
    private final ResidentLifecycleHandler lifecycle;

    /** Residents of the landmarks in {@code repositories}, reported to {@code events}. */
    public ResidentSlice(
            LandmarkReportHandler events, Function<ServerLevel, LandmarkRepository> repositories) {
        lifecycle = new ResidentLifecycleHandler(events, repositories);
    }

    /** What is told of the landmarks whose residents are due. */
    public ResidentLifecycleHandler lifecycle() {
        return lifecycle;
    }

    /** Listens for what happens to residents. */
    public void register(IEventBus gameBus) {
        lifecycle.register(gameBus);
    }
}
