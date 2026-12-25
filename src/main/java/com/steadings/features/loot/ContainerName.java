package com.steadings.features.loot;

import static com.steadings.core.constants.LootConstants.COMPONENTS_KEY;
import static com.steadings.core.constants.LootConstants.CONTAINER_NAME_KEY;
import static com.steadings.core.constants.LootConstants.CUSTOM_NAME_COMPONENT;

import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * The marker name in a block entity's saved data. Containers keep a custom name under "CustomName";
 * blocks that do not take the name of the item they were placed from, such as decorated pots, keep
 * it among their "components".
 */
public final class ContainerName {

    private ContainerName() {}

    /**
     * @return what follows "steadings:", see LootMarkers.marked
     */
    public static Optional<String> marked(CompoundTag data) {
        String name =
                data.contains(CONTAINER_NAME_KEY, Tag.TAG_STRING)
                        ? data.getString(CONTAINER_NAME_KEY)
                        : data.getCompound(COMPONENTS_KEY).getString(CUSTOM_NAME_COMPONENT);
        return name.isEmpty() ? Optional.empty() : LootMarkers.marked(name);
    }

    /** Takes the name away and leaves everything else. */
    static void remove(CompoundTag data) {
        data.remove(CONTAINER_NAME_KEY);
        if (!data.contains(COMPONENTS_KEY, Tag.TAG_COMPOUND)) return;
        CompoundTag components = data.getCompound(COMPONENTS_KEY);
        components.remove(CUSTOM_NAME_COMPONENT);
        if (components.isEmpty()) data.remove(COMPONENTS_KEY);
    }
}
