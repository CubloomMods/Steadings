package com.steadings.features.loot;

import java.util.Optional;

/**
 * Tables under "steadings:" are the creator's own, from config/steadings/loot_tables/; every other
 * namespace belongs to someone else.
 */
public final class LootTableIds {
    private static final String LOCAL = "steadings:";

    private LootTableIds() {}

    /**
     * The path below loot_tables/, without ".json", of a table of the creator's own; empty for
     * anyone else's.
     */
    public static Optional<String> localPath(String id) {
        return id.startsWith(LOCAL) ? Optional.of(id.substring(LOCAL.length())) : Optional.empty();
    }
}
