package com.steadings.features.loot.data.models;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** One container's position in a template and its loot table, as saved. */
public record ContainerTableModel(BlockPos at, ResourceLocation table) {
    /** How it is written with a generated structure. */
    public static final Codec<ContainerTableModel> CODEC =
            RecordCodecBuilder.create(i ->
                    i.group(
                                    BlockPos.CODEC.fieldOf("at").forGetter(ContainerTableModel::at),
                                    ResourceLocation.CODEC
                                            .fieldOf("table")
                                            .forGetter(ContainerTableModel::table))
                            .apply(i, ContainerTableModel::new));
}
