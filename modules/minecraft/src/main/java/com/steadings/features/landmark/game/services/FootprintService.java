package com.steadings.features.landmark.game.services;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Which columns a building stands on, read from its template, so that it is known before the chunks
 * holding them are made.
 */
public final class FootprintService {
    /** The bottom layer's blocks of each template read so far, counted in the template. */
    private static final Map<StructureTemplate, List<BlockPos>> BOTTOMS =
            Collections.synchronizedMap(new WeakHashMap<>());

    /** No instances: only static members. */
    private FootprintService() {}

    /** The columns, as packed x and z, under the solid blocks of a placed template's bottom. */
    public static Set<Long> columns(
            StructureTemplate template, BlockPos origin, Rotation rotation) {
        List<BlockPos> bottom = BOTTOMS.get(template);
        if (bottom == null) {
            bottom = bottom(template);
            BOTTOMS.put(template, bottom);
        }
        Set<Long> columns = new HashSet<>();
        for (BlockPos pos : bottom) {
            BlockPos placed =
                    StructureTemplate.transform(pos, Mirror.NONE, rotation, BlockPos.ZERO)
                            .offset(origin);
            columns.add(ChunkPos.asLong(placed.getX(), placed.getZ()));
        }
        return columns;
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
