package com.steadings.features.instance;

import static com.steadings.core.constants.InstanceConstants.POWDER;

import java.util.List;
import java.util.Set;

/**
 * Which blocks a real anchor may turn into and still be that anchor: what the game makes of a block
 * by itself or by a tool. Anything else in its place means the anchor was removed. Blocks are named
 * by their ids.
 */
public final class RealBlockChanges {
    private static final List<Set<String>> FAMILIES =
            List.of(
                    Set.of(
                            "minecraft:dirt",
                            "minecraft:grass_block",
                            "minecraft:mycelium",
                            "minecraft:podzol",
                            "minecraft:coarse_dirt",
                            "minecraft:rooted_dirt",
                            "minecraft:dirt_path",
                            "minecraft:farmland"),
                    Set.of("minecraft:sponge", "minecraft:wet_sponge"),
                    Set.of(
                            "minecraft:netherrack",
                            "minecraft:crimson_nylium",
                            "minecraft:warped_nylium"));
    private static final List<String> COPPER_AGES =
            List.of("waxed_", "exposed_", "weathered_", "oxidized_");

    private RealBlockChanges() {}

    /**
     * Whether a block turning into another is still the same anchor, such as grass to dirt or
     * weathering copper.
     */
    public static boolean allows(String from, String to) {
        if (FAMILIES.stream().anyMatch(family -> family.contains(from) && family.contains(to)))
            return true;
        if (from.contains("copper") && copper(from).equals(copper(to))) return true;
        if (from.endsWith("_concrete" + POWDER))
            return to.equals(from.substring(0, from.length() - POWDER.length()));
        return to.equals(from.replace(":", ":stripped_"));
    }

    private static String copper(String id) {
        String plain = id;
        for (String age : COPPER_AGES) plain = plain.replace(age, "");
        return plain.replace("copper_block", "copper");
    }
}
