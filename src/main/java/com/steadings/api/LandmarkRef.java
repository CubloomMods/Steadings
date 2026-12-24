package com.steadings.api;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/**
 * The lasting identity of a generated landmark. Save these three values to ask about the landmark
 * again later.
 *
 * @param type the structure id, such as steadings:watchtower
 * @param start the chunk the structure starts in; a vanilla structure search for the type gives a
 *     position in that chunk
 */
public record LandmarkRef(ResourceKey<Level> dimension, ResourceLocation type, ChunkPos start) {}
