package com.steadings.features.anchor.domain.calculators;

import static com.steadings.core.constants.Constants.Instance.BLOCK_FAMILIES;
import static com.steadings.core.constants.Constants.Instance.COPPER_AGES;
import static com.steadings.core.constants.Constants.Instance.POWDER;

/**
 * Which blocks a real anchor may turn into and still be that anchor: what the game makes of a block
 * by itself or by a tool. Anything else in its place means the anchor was removed. Blocks are named
 * by their ids.
 */
public final class BlockChangeCalculator {

    /** No instances: only static members. */
    private BlockChangeCalculator() {}

    /**
     * Whether a block turning into another is still the same anchor, such as grass to dirt or
     * weathering copper.
     */
    public static boolean allows(String from, String to) {
        if (BLOCK_FAMILIES.stream()
                .anyMatch(family -> family.contains(from) && family.contains(to))) return true;
        if (from.contains("copper") && copper(from).equals(copper(to))) return true;
        if (from.endsWith("_concrete" + POWDER))
            return to.equals(from.substring(0, from.length() - POWDER.length()));
        return to.equals(from.replace(":", ":stripped_"));
    }

    /** A block id without the prefixes copper takes as it ages or is waxed. */
    private static String copper(String id) {
        String plain = id;
        for (String age : COPPER_AGES) plain = plain.replace(age, "");
        return plain.replace("copper_block", "copper");
    }
}
