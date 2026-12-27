package com.steadings.shared.game.mappers;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Turns an entity into the player it stands for. */
public final class PlayerMapper {
    /** No instances: only static members. */
    private PlayerMapper() {}

    /** A real player's id. A fake player is a machine and nobody is responsible through it. */
    public static Optional<UUID> player(Entity entity) {
        return entity instanceof ServerPlayer player && !(player instanceof FakePlayer)
                ? Optional.of(player.getUUID())
                : Optional.empty();
    }
}
