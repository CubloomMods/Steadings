package com.steadings.landmark;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.TagParser;

import java.util.Set;

/** The top-level keys of an SNBT compound, read by Minecraft's own parser. */
public final class SnbtKeys {
    private SnbtKeys() {}

    public static Set<String> of(String snbt) {
        try {
            return TagParser.parseTag(snbt).getAllKeys();
        } catch (CommandSyntaxException invalid) {
            throw new IllegalArgumentException(invalid.getMessage(), invalid);
        }
    }
}
