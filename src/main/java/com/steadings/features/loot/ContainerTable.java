package com.steadings.features.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** One container's position in a template and its loot table, as saved. */
record ContainerTable(BlockPos at, ResourceLocation table) {
    /** How it is written with a generated structure. */
    static final Codec<ContainerTable> CODEC =
            RecordCodecBuilder.create(i ->
                    i.group(
                                    BlockPos.CODEC.fieldOf("at").forGetter(ContainerTable::at),
                                    ResourceLocation.CODEC
                                            .fieldOf("table")
                                            .forGetter(ContainerTable::table))
                            .apply(i, ContainerTable::new));
}
