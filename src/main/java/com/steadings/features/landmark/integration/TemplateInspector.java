package com.steadings.features.landmark.integration;

import static com.steadings.core.constants.LandmarkConstants.ANCHOR;
import static com.steadings.core.constants.LandmarkConstants.MAX_NBT_BYTES;
import static com.steadings.core.constants.LandmarkConstants.MAX_WIDTH;

import com.steadings.features.landmark.domain.TemplateCheck;
import com.steadings.features.loot.ContainerName;
import com.steadings.features.resident.domain.Markers;
import com.steadings.shared.Point;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;

/**
 * Checks that a file is a structure template Minecraft can place, and collects its resident markers
 * and marked containers.
 */
public final class TemplateInspector {

    private static final String AIR = "minecraft:air";

    private TemplateInspector() {}

    /** Reads a template file and reports its slots and containers, or why it cannot be used. */
    public static TemplateCheck inspect(byte[] file) {
        try {
            CompoundTag root =
                    NbtIo.readCompressed(
                            new ByteArrayInputStream(file), NbtAccounter.create(MAX_NBT_BYTES));
            ListTag size = root.getList("size", Tag.TAG_INT);
            if (size.size() != 3
                    || size.getInt(0) < 1
                    || size.getInt(1) < 1
                    || size.getInt(2) < 1) {
                return TemplateCheck.unusable("it has no valid \"size\"");
            }
            ListTag palette =
                    root.contains("palettes", Tag.TAG_LIST)
                            ? root.getList("palettes", Tag.TAG_LIST).getList(0)
                            : root.getList("palette", Tag.TAG_COMPOUND);
            ListTag blocks = root.getList("blocks", Tag.TAG_COMPOUND);
            if (palette.isEmpty() || blocks.isEmpty())
                return TemplateCheck.unusable("it has no blocks");
            Set<String> slots = new HashSet<>();
            Map<String, Set<String>> containers = new HashMap<>();
            int anchors = 0;
            Map<Point, String> placed = new HashMap<>();
            for (int i = 0; i < blocks.size(); i++) {
                CompoundTag block = blocks.getCompound(i);
                int state = block.getInt("state");
                if (block.getList("pos", Tag.TAG_INT).size() != 3
                        || state < 0
                        || state >= palette.size()) {
                    return TemplateCheck.unusable("block " + i + " has no valid position or state");
                }
                String name = palette.getCompound(state).getString("Name");
                if (name.equals(ANCHOR)) anchors++;
                if (!name.equals(AIR)) {
                    ListTag at = block.getList("pos", Tag.TAG_INT);
                    placed.put(new Point(at.getInt(0), at.getInt(1), at.getInt(2)), name);
                }
                CompoundTag data = block.getCompound("nbt");
                if (data.getString("mode").equals("DATA"))
                    Markers.slotOf(data.getString("metadata")).ifPresent(slots::add);
                ContainerName.marked(data)
                        .ifPresent(marker ->
                                containers
                                        .computeIfAbsent(marker, key -> new HashSet<>())
                                        .add(name));
            }
            if (anchors > 1)
                return TemplateCheck.unusable(
                        "it has " + anchors + " " + ANCHOR + " blocks; a landmark has one anchor");
            Point measured = new Point(size.getInt(0), size.getInt(1), size.getInt(2));
            if (Math.max(size.getInt(0), size.getInt(2)) <= MAX_WIDTH)
                return TemplateCheck.usable(slots, containers).sized(measured).holding(placed);
            return TemplateCheck.oversized(
                            slots,
                            containers,
                            "it is more than "
                                    + MAX_WIDTH
                                    + " blocks wide; Minecraft leaves out what is further than 8 chunks from the start")
                    .sized(measured)
                    .holding(placed);
        } catch (IOException | RuntimeException unreadable) {
            return TemplateCheck.unusable(
                    "it is not a structure template (" + unreadable.getMessage() + ")");
        }
    }
}
