package com.steadings.features.loot;

import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * The marker name in a block entity's saved data. Containers keep a custom name under "CustomName";
 * blocks that do not take the name of the item they were placed from, such as decorated pots, keep
 * it among their "components".
 */
public final class ContainerName {
    private static final String NAME = "CustomName";
    private static final String COMPONENTS = "components";
    private static final String COMPONENT = "minecraft:custom_name";

    private ContainerName() {}

    /**
     * @return what follows "steadings:", see LootMarkers.marked
     */
    public static Optional<String> marked(CompoundTag data) {
        String name =
                data.contains(NAME, Tag.TAG_STRING)
                        ? data.getString(NAME)
                        : data.getCompound(COMPONENTS).getString(COMPONENT);
        return name.isEmpty() ? Optional.empty() : LootMarkers.marked(name);
    }

    /** Takes the name away and leaves everything else. */
    static void remove(CompoundTag data) {
        data.remove(NAME);
        if (!data.contains(COMPONENTS, Tag.TAG_COMPOUND)) return;
        CompoundTag components = data.getCompound(COMPONENTS);
        components.remove(COMPONENT);
        if (components.isEmpty()) data.remove(COMPONENTS);
    }
}
