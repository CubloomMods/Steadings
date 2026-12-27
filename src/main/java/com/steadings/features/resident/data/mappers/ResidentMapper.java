package com.steadings.features.resident.data.mappers;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.Facing;
import com.steadings.core.constants.Enums.Protection;
import com.steadings.features.resident.domain.entities.MannerEntity;
import com.steadings.features.resident.domain.entities.ResidentEntity;
import com.steadings.features.resident.domain.entities.ResidentPolicyEntity;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * A resident as the generated structure and the landmark state save it, in the field names of the
 * landmark file.
 */
public final class ResidentMapper {
    /** The set of protections as it is saved. */
    private static final Codec<Set<Protection>> PROTECTIONS =
            named(Protection.class)
                    .listOf()
                    .xmap(Set::copyOf, set -> set.stream().sorted().toList());

    /** How a resident stands and moves, with each usual value left out. */
    private static final MapCodec<MannerEntity> MANNER =
            RecordCodecBuilder.mapCodec(i ->
                    i.group(
                                    named(Facing.class)
                                            .optionalFieldOf("facing", MannerEntity.USUAL.facing())
                                            .forGetter(MannerEntity::facing),
                                    Codec.DOUBLE
                                            .optionalFieldOf(
                                                    "homeSpeed", MannerEntity.USUAL.homeSpeed())
                                            .forGetter(MannerEntity::homeSpeed),
                                    Codec.DOUBLE
                                            .optionalFieldOf(
                                                    "chaseRange", MannerEntity.USUAL.chaseRange())
                                            .forGetter(MannerEntity::chaseRange),
                                    Codec.DOUBLE
                                            .optionalFieldOf(
                                                    "fleeNear", MannerEntity.USUAL.fleeNear())
                                            .forGetter(MannerEntity::fleeNear),
                                    Codec.INT
                                            .optionalFieldOf(
                                                    "fleeAway", MannerEntity.USUAL.fleeAway())
                                            .forGetter(MannerEntity::fleeAway),
                                    Codec.DOUBLE
                                            .optionalFieldOf(
                                                    "fleeSpeed", MannerEntity.USUAL.fleeSpeed())
                                            .forGetter(MannerEntity::fleeSpeed))
                            .apply(i, MannerEntity::new));

    /** How a resident's policy is saved. */
    private static final MapCodec<ResidentPolicyEntity> POLICY =
            RecordCodecBuilder.mapCodec(i ->
                    i.group(
                                    named(CombatMode.class)
                                            .optionalFieldOf("combat", CombatMode.NATIVE)
                                            .forGetter(ResidentPolicyEntity::combat),
                                    ExtraCodecs.POSITIVE_INT
                                            .optionalFieldOf("homeRadius")
                                            .forGetter(ResidentPolicyEntity::homeRadius),
                                    PROTECTIONS
                                            .optionalFieldOf("protectFrom", Set.of())
                                            .forGetter(ResidentPolicyEntity::protectFrom),
                                    Codec.BOOL
                                            .optionalFieldOf("dropLoot", true)
                                            .forGetter(ResidentPolicyEntity::dropLoot),
                                    MANNER.forGetter(ResidentPolicyEntity::manner))
                            .apply(i, ResidentPolicyEntity::new));

    /** How a resident is saved, with the field names of the landmark file. */
    public static final Codec<ResidentEntity> CODEC =
            RecordCodecBuilder.create(i ->
                    i.group(
                                    ResourceLocation.CODEC
                                            .fieldOf("entity")
                                            .forGetter((ResidentEntity resident) ->
                                                    ResourceLocation.parse(resident.entity())),
                                    Codec.STRING
                                            .optionalFieldOf("nbt")
                                            .forGetter(ResidentEntity::nbt),
                                    ExtraCodecs.POSITIVE_INT
                                            .optionalFieldOf("respawnSeconds")
                                            .forGetter(ResidentEntity::respawnSeconds),
                                    POLICY.forGetter(ResidentEntity::policy))
                            .apply(
                                    i,
                                    (entity, nbt, respawn, policy) ->
                                            new ResidentEntity(
                                                    entity.toString(), nbt, respawn, policy)));

    /** No instances: only static members. */
    private ResidentMapper() {}

    /** Saves an enum value by its lower-case name. */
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
