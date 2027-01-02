package com.steadings.features.landmark.data.models;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.steadings.core.constants.Enums.FoundationStyle;
import com.steadings.features.landmark.domain.entities.FoundationEntity;
import java.util.List;
import java.util.Locale;

/** How what goes under a building is saved with its structure. */
public final class FoundationModel {
    /** No instances: only static members. */
    private FoundationModel() {}

    /** The style, by its lower-case name. */
    private static final Codec<FoundationStyle> STYLE =
            Codec.STRING.xmap(
                    name -> FoundationStyle.valueOf(name.toUpperCase(Locale.ROOT)),
                    style -> style.name().toLowerCase(Locale.ROOT));

    /** Reads and writes the four settings. */
    public static final Codec<FoundationEntity> CODEC =
            RecordCodecBuilder.create(i ->
                    i.group(
                                    STYLE.fieldOf("style").forGetter(FoundationEntity::style),
                                    Codec.INT.fieldOf("depth").forGetter(FoundationEntity::depth),
                                    Codec.INT.fieldOf("slope").forGetter(FoundationEntity::slope),
                                    Codec.STRING
                                            .listOf()
                                            .optionalFieldOf("blocks", List.of())
                                            .forGetter(FoundationEntity::blocks))
                            .apply(i, FoundationEntity::new));
}
