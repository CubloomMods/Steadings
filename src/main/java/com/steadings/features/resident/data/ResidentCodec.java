package com.steadings.features.resident.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.Protection;
import com.steadings.features.resident.domain.Resident;
import com.steadings.features.resident.domain.ResidentPolicy;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * A resident as the generated structure and the landmark state save it, in the field names of the
 * landmark file.
 */
public final class ResidentCodec {
    private static final Codec<Set<Protection>> PROTECTIONS =
            named(Protection.class)
                    .listOf()
                    .xmap(Set::copyOf, set -> set.stream().sorted().toList());

    private static final MapCodec<ResidentPolicy> POLICY =
            RecordCodecBuilder.mapCodec(i ->
                    i.group(
                                    named(CombatMode.class)
                                            .optionalFieldOf("combat", CombatMode.NATIVE)
                                            .forGetter(ResidentPolicy::combat),
                                    ExtraCodecs.POSITIVE_INT
                                            .optionalFieldOf("homeRadius")
                                            .forGetter(ResidentPolicy::homeRadius),
                                    PROTECTIONS
                                            .optionalFieldOf("protectFrom", Set.of())
                                            .forGetter(ResidentPolicy::protectFrom),
                                    Codec.BOOL
                                            .optionalFieldOf("dropLoot", true)
                                            .forGetter(ResidentPolicy::dropLoot))
                            .apply(i, ResidentPolicy::new));

    /** How a resident is saved, with the field names of the landmark file. */
    public static final Codec<Resident> CODEC =
            RecordCodecBuilder.create(i ->
                    i.group(
                                    ResourceLocation.CODEC
                                            .fieldOf("entity")
                                            .forGetter((Resident resident) ->
                                                    ResourceLocation.parse(resident.entity())),
                                    Codec.STRING.optionalFieldOf("nbt").forGetter(Resident::nbt),
                                    ExtraCodecs.POSITIVE_INT
                                            .optionalFieldOf("respawnSeconds")
                                            .forGetter(Resident::respawnSeconds),
                                    POLICY.forGetter(Resident::policy))
                            .apply(
                                    i,
                                    (entity, nbt, respawn, policy) ->
                                            new Resident(entity.toString(), nbt, respawn, policy)));

    private ResidentCodec() {}

    private static <E extends Enum<E>> Codec<E> named(Class<E> type) {
        return Codec.STRING.comapFlatMap(
                name ->
                        List.of(type.getEnumConstants()).stream()
                                .filter(constant ->
                                        constant.name().toLowerCase(Locale.ROOT).equals(name))
                                .findFirst()
                                .map(DataResult::success)
                                .orElseGet(() ->
                                        DataResult.error(() ->
                                                "unknown " + type.getSimpleName() + " " + name)),
                constant -> constant.name().toLowerCase(Locale.ROOT));
    }
}
