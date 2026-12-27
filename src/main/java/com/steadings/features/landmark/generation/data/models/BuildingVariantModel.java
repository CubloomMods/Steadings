package com.steadings.features.landmark.generation.data.models;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/** One building a landmark can generate as, and where things go in it. */
public record BuildingVariantModel(
        ResourceLocation template,
        int weight,
        Map<String, List<BlockPos>> residents,
        Map<String, List<BlockPos>> containers,
        Optional<BlockPos> anchor) {
    /** How it is written with the structure. */
    public static final Codec<BuildingVariantModel> CODEC =
            RecordCodecBuilder.create(i ->
                    i.group(
                                    ResourceLocation.CODEC
                                            .fieldOf("template")
                                            .forGetter(BuildingVariantModel::template),
                                    ExtraCodecs.POSITIVE_INT
                                            .fieldOf("weight")
                                            .forGetter(BuildingVariantModel::weight),
                                    Codec.unboundedMap(Codec.STRING, BlockPos.CODEC.listOf())
                                            .optionalFieldOf("residents", Map.of())
                                            .forGetter(BuildingVariantModel::residents),
                                    Codec.unboundedMap(Codec.STRING, BlockPos.CODEC.listOf())
                                            .optionalFieldOf("loot", Map.of())
                                            .forGetter(BuildingVariantModel::containers),
                                    BlockPos.CODEC
                                            .optionalFieldOf("anchor")
                                            .forGetter(BuildingVariantModel::anchor))
                            .apply(i, BuildingVariantModel::new));
}
