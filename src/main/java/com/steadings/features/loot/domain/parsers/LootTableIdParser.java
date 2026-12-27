package com.steadings.features.loot.domain.parsers;

import static com.steadings.core.constants.Constants.Loot.LOCAL_LOOT_PREFIX;

import java.util.Optional;

/**
 * Tables under "steadings:" are the creator's own, from config/steadings/loot_tables/; every other
 * namespace belongs to someone else.
 */
public final class LootTableIdParser {

    /** No instances: only static members. */
    private LootTableIdParser() {}

    /**
     * The path below loot_tables/, without ".json", of a table of the creator's own; empty for
     * anyone else's.
     */
    public static Optional<String> localPath(String id) {
        return id.startsWith(LOCAL_LOOT_PREFIX)
                ? Optional.of(id.substring(LOCAL_LOOT_PREFIX.length()))
                : Optional.empty();
    }
}
