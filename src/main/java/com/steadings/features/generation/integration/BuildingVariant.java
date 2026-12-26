package com.steadings.features.generation.integration;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/** One building a landmark can generate as, and where things go in it. */
record BuildingVariant(
        ResourceLocation template,
        int weight,
        Map<String, List<BlockPos>> residents,
        Map<String, List<BlockPos>> containers,
        Optional<BlockPos> anchor) {
    /** How it is written with the structure. */
    static final Codec<BuildingVariant> CODEC =
            RecordCodecBuilder.create(i ->
                    i.group(
                                    ResourceLocation.CODEC
                                            .fieldOf("template")
                                            .forGetter(BuildingVariant::template),
                                    ExtraCodecs.POSITIVE_INT
                                            .fieldOf("weight")
                                            .forGetter(BuildingVariant::weight),
                                    Codec.unboundedMap(Codec.STRING, BlockPos.CODEC.listOf())
                                            .optionalFieldOf("residents", Map.of())
                                            .forGetter(BuildingVariant::residents),
                                    Codec.unboundedMap(Codec.STRING, BlockPos.CODEC.listOf())
                                            .optionalFieldOf("loot", Map.of())
                                            .forGetter(BuildingVariant::containers),
                                    BlockPos.CODEC
                                            .optionalFieldOf("anchor")
                                            .forGetter(BuildingVariant::anchor))
                            .apply(i, BuildingVariant::new));
}
