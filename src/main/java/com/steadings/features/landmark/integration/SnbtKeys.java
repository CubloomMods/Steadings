package com.steadings.features.landmark.integration;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.steadings.core.errors.exceptions.FailureException;
import java.util.Set;
import net.minecraft.nbt.TagParser;

/** The top-level keys of an SNBT compound, read by Minecraft's own parser. */
public final class SnbtKeys {
    /** No instances: only static members. */
    private SnbtKeys() {}

    /**
     * The top-level keys of SNBT text. Throws {@code IllegalArgumentException} when the text cannot
     * be read.
     */
    public static Set<String> of(String snbt) {
        try {
            return TagParser.parseTag(snbt).getAllKeys();
        } catch (CommandSyntaxException invalid) {
            throw FailureException.unreadable(invalid.getMessage(), invalid);
        }
    }
}
