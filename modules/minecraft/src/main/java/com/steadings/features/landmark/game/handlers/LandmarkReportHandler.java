package com.steadings.features.landmark.game.handlers;

import com.steadings.features.anchor.game.handlers.AnchorRemovalHandler;
import com.steadings.features.landmark.domain.entities.LandmarkEventEntity;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** What other features report to landmarks. */
public interface LandmarkReportHandler extends AnchorRemovalHandler {
    /** Queues an event for delivery. */
    void publish(MinecraftServer server, LandmarkEventEntity event);

    /** Takes back a death that has not been delivered. */
    void withdrawDeath(UUID entity);

    /** Runs a removal of the block at a position, naming who is responsible. */
    <T> T removingAnchor(
            ServerLevel level, BlockPos pos, Optional<UUID> player, Supplier<T> removal);

    /** Destroys whatever is anchored at a block that no longer holds its anchor. */
    void anchorLost(ServerLevel level, BlockPos pos);
}
