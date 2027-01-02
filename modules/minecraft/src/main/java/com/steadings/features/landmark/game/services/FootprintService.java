package com.steadings.features.landmark.game.services;

import static com.steadings.core.constants.Constants.Generation.ISLAND_REACH;
import static com.steadings.core.constants.Constants.Generation.SLOPE_REACH;

import com.steadings.features.landmark.domain.calculators.FoundationCalculator;
import com.steadings.features.landmark.domain.entities.DistanceFieldEntity;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Which columns a building stands on, read from its template, so that it is known before the chunks
 * holding them are made.
 */
public final class FootprintService {
    /** Each template's distance field for each turn, worked out the first time it is asked for. */
    private static final Map<StructureTemplate, Map<Rotation, DistanceFieldEntity>> FIELDS =
            Collections.synchronizedMap(new WeakHashMap<>());

    /** Each template's distances in from its edge, for each turn. */
    private static final Map<StructureTemplate, Map<Rotation, DistanceFieldEntity>> INWARD =
            Collections.synchronizedMap(new WeakHashMap<>());

    /** No instances: only static members. */
    private FootprintService() {}

    /**
     * How far the columns around a turned template lie from the solid blocks of its bottom, counted
     * from where the template is placed.
     */
    public static DistanceFieldEntity distances(StructureTemplate template, Rotation rotation) {
        return FIELDS.computeIfAbsent(template, key -> new ConcurrentHashMap<>())
                .computeIfAbsent(
                        rotation,
                        turn ->
                                FoundationCalculator.distances(
                                        columns(template, turn), SLOPE_REACH));
    }

    /** How far in from the edge of its bottom each column of a turned template lies. */
    public static DistanceFieldEntity inward(StructureTemplate template, Rotation rotation) {
        return INWARD.computeIfAbsent(template, key -> new ConcurrentHashMap<>())
                .computeIfAbsent(
                        rotation,
                        turn ->
                                FoundationCalculator.distances(
                                        FoundationCalculator.outside(columns(template, turn)),
                                        ISLAND_REACH));
    }

    /** The x and z of each solid block of a turned template's bottom. */
    private static List<int[]> columns(StructureTemplate template, Rotation rotation) {
        return bottom(template).stream()
                .map(pos -> StructureTemplate.transform(pos, Mirror.NONE, rotation, BlockPos.ZERO))
                .map(pos -> new int[] {pos.getX(), pos.getZ()})
                .toList();
    }

    /** Where the template's lowest layer is solid, read from its saved form. */
    private static List<BlockPos> bottom(StructureTemplate template) {
        CompoundTag saved = template.save(new CompoundTag());
        ListTag palette =
                saved.contains("palettes", Tag.TAG_LIST)
                        ? saved.getList("palettes", Tag.TAG_LIST).getList(0)
                        : saved.getList("palette", Tag.TAG_COMPOUND);
        boolean[] solid = new boolean[palette.size()];
        for (int state = 0; state < solid.length; state++) {
            solid[state] =
                    !NbtUtils.readBlockState(
                                    BuiltInRegistries.BLOCK.asLookup(), palette.getCompound(state))
                            .canBeReplaced();
        }
        return saved.getList("blocks", Tag.TAG_COMPOUND).stream()
                .map(CompoundTag.class::cast)
                .filter(block -> solid[block.getInt("state")])
                .map(block -> block.getList("pos", Tag.TAG_INT))
                .filter(pos -> pos.getInt(1) == 0)
                .map(pos -> new BlockPos(pos.getInt(0), 0, pos.getInt(2)))
                .toList();
    }
}
