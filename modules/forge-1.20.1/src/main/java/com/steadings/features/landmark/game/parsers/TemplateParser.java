package com.steadings.features.landmark.game.parsers;

import static com.steadings.core.constants.Constants.Landmark.MAX_NBT_BYTES;
import static com.steadings.core.constants.Constants.Landmark.MAX_WIDTH;

import com.steadings.features.anchor.game.mappers.AnchorSettingsMapper;
import com.steadings.features.landmark.domain.entities.TemplateCheckEntity;
import com.steadings.shared.domain.entities.PointEntity;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.GZIPInputStream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;

/**
 * Checks that a file is a structure template Minecraft can place, and collects its size and blocks.
 */
public final class TemplateParser {

    /** No instances: only static members. */
    private TemplateParser() {}

    /** Reads a template file and reports its size and blocks, or why it cannot be used. */
    public static TemplateCheckEntity inspect(byte[] file) {
        try (DataInputStream data =
                new DataInputStream(
                        new BufferedInputStream(
                                new GZIPInputStream(new ByteArrayInputStream(file))))) {
            return inspect(NbtIo.read(data, new NbtAccounter(MAX_NBT_BYTES)));
        } catch (IOException | RuntimeException unreadable) {
            return TemplateCheckEntity.unusable(
                    "it is not a structure template (" + unreadable.getMessage() + ")");
        }
    }

    /** The same for a template already read, such as one an installed mod ships. */
    public static TemplateCheckEntity inspect(CompoundTag root) {
        try {
            ListTag size = root.getList("size", Tag.TAG_INT);
            if (size.size() != 3
                    || size.getInt(0) < 1
                    || size.getInt(1) < 1
                    || size.getInt(2) < 1) {
                return TemplateCheckEntity.unusable("it has no valid \"size\"");
            }
            ListTag palette =
                    root.contains("palettes", Tag.TAG_LIST)
                            ? root.getList("palettes", Tag.TAG_LIST).getList(0)
                            : root.getList("palette", Tag.TAG_COMPOUND);
            ListTag blocks = root.getList("blocks", Tag.TAG_COMPOUND);
            if (palette.isEmpty() || blocks.isEmpty())
                return TemplateCheckEntity.unusable("it has no blocks");
            Map<PointEntity, String> placed = new HashMap<>();
            Set<PointEntity> keepable = new HashSet<>();
            for (int i = 0; i < blocks.size(); i++) {
                CompoundTag block = blocks.getCompound(i);
                int state = block.getInt("state");
                if (block.getList("pos", Tag.TAG_INT).size() != 3
                        || state < 0
                        || state >= palette.size()) {
                    return TemplateCheckEntity.unusable(
                            "block " + i + " has no valid position or state");
                }
                String name = palette.getCompound(state).getString("Name");
                ListTag at = block.getList("pos", Tag.TAG_INT);
                PointEntity point = new PointEntity(at.getInt(0), at.getInt(1), at.getInt(2));
                placed.put(point, name);
                if (canBeKept(root, palette.getCompound(state), state, name)) keepable.add(point);
            }
            PointEntity measured = new PointEntity(size.getInt(0), size.getInt(1), size.getInt(2));
            if (Math.max(size.getInt(0), size.getInt(2)) <= MAX_WIDTH)
                return TemplateCheckEntity.usable()
                        .sized(measured)
                        .holding(placed)
                        .keeping(keepable);
            return TemplateCheckEntity.oversized(
                            "it is more than "
                                    + MAX_WIDTH
                                    + " blocks wide; Minecraft leaves out what is further than 8 chunks from the start")
                    .sized(measured)
                    .holding(placed)
                    .keeping(keepable);
        } catch (RuntimeException unreadable) {
            return TemplateCheckEntity.unusable(
                    "it is not a structure template (" + unreadable.getMessage() + ")");
        }
    }

    /**
     * Whether the block of a palette entry can stay as the anchor: one that is placed as it is, in
     * one piece, and the same whichever palette the template is placed with.
     */
    private static boolean canBeKept(CompoundTag root, CompoundTag entry, int state, String name) {
        if (name.equals("minecraft:structure_block") || name.equals("minecraft:jigsaw"))
            return false;
        ListTag palettes = root.getList("palettes", Tag.TAG_LIST);
        for (int i = 0; i < palettes.size(); i++) {
            if (!palettes.getList(i)
                    .getCompound(state)
                    .equals(palettes.getList(0).getCompound(state))) return false;
        }
        // With its properties: whether a chest is half of a double one is one of them.
        CompoundTag properties = entry.getCompound("Properties");
        String written =
                properties.isEmpty()
                        ? name
                        : properties.getAllKeys().stream()
                                .sorted()
                                .map(key -> key + "=" + properties.getString(key))
                                .collect(Collectors.joining(",", name + "[", "]"));
        return AnchorSettingsMapper.block(written).isPresent();
    }
}
