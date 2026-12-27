package com.steadings.shared.game.services;

import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** Finds dimensions by their saved names. */
public final class DimensionService {
    /** No instances: only static members. */
    private DimensionService() {}

    /** The loaded dimension a saved id names, if the server has it. */
    public static Optional<ServerLevel> level(MinecraftServer server, String dimension) {
        return Optional.ofNullable(ResourceLocation.tryParse(dimension))
                .map(id -> server.getLevel(ResourceKey.create(Registries.DIMENSION, id)));
    }
}
