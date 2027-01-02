package com.steadings.features.landmark.data.models;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.steadings.core.constants.Enums.KeepOut;
import com.steadings.features.landmark.domain.entities.KeepOutEntity;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** How what a landmark keeps out is saved with its structure. */
public final class KeepOutModel {
    /** No instances: only static members. */
    private KeepOutModel() {}

    /** One kind, by its lower-case name. */
    private static final Codec<KeepOut> KIND =
            Codec.STRING.xmap(
                    name -> KeepOut.valueOf(name.toUpperCase(Locale.ROOT)),
                    kind -> kind.name().toLowerCase(Locale.ROOT));

    /** Reads and writes the kinds and the margin. */
    public static final Codec<KeepOutEntity> CODEC =
            RecordCodecBuilder.create(i ->
                    i.group(
                                    KIND.listOf()
                                            .fieldOf("kinds")
                                            .forGetter(entity -> List.copyOf(entity.kinds())),
                                    Codec.INT
                                            .optionalFieldOf("margin")
                                            .forGetter(KeepOutEntity::margin))
                            .apply(
                                    i,
                                    (kinds, margin) ->
                                            new KeepOutEntity(Set.copyOf(kinds), margin)));
}
