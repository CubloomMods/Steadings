package com.steadings.features.landmark.reaction.game.gateways;

import com.steadings.features.reaction.domain.gateways.ArrivalGateway;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/** One entity that is ready to be added. */
record ReadyArrivalGateway(ServerLevel level, Entity entity) implements ArrivalGateway {
    @Override
    public UUID id() {
        return entity.getUUID();
    }

    @Override
    public long chunk() {
        return entity.chunkPosition().toLong();
    }

    @Override
    public boolean add() {
        if (!level.addFreshEntity(entity)) return false;
        entity.getPassengers()
                .forEach(rider -> rider.getSelfAndPassengers().forEach(level::addFreshEntity));
        return true;
    }
}
