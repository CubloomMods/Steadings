package com.steadings.features.landmark.data.models;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.steadings.features.landmark.domain.entities.ClearEntity;

/** How what is cleared around a building is saved with its structure. */
public final class ClearModel {
    /** No instances: only static members. */
    private ClearModel() {}

    /** Reads and writes the three distances. */
    public static final Codec<ClearEntity> CODEC =
            RecordCodecBuilder.create(i ->
                    i.group(
                                    Codec.INT
                                            .optionalFieldOf("above", 0)
                                            .forGetter(ClearEntity::above),
                                    Codec.INT
                                            .optionalFieldOf("below", 0)
                                            .forGetter(ClearEntity::below),
                                    Codec.INT
                                            .optionalFieldOf("sides", 0)
                                            .forGetter(ClearEntity::sides))
                            .apply(i, ClearEntity::new));
}
