package com.steadings.api;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/** The lasting identity of a generated landmark. Save these three values to ask about it later. */
public record LandmarkRef(
        ResourceKey<Level> dimension,
        /** The structure id, such as steadings:watchtower. */
        ResourceLocation type,
        /**
         * The chunk the structure starts in; a vanilla search for the type gives a position in it.
         */
        ChunkPos start) {}
