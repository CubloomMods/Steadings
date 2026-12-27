package com.steadings.features.landmark.domain.entities;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Everything one world load uses: the landmarks that will generate, the creator's loot tables and
 * what was wrong with the rest.
 *
 * @param lootTables file bytes by their path below loot_tables/, without ".json"
 */
public record LandmarkSnapshotEntity(
        List<LoadedLandmarkEntity> landmarks,
        Map<String, byte[]> lootTables,
        List<String> problems) {
    public LandmarkSnapshotEntity {
        landmarks = List.copyOf(landmarks);
        lootTables = copy(lootTables);
        problems = List.copyOf(problems);
    }

    @Override
    public Map<String, byte[]> lootTables() {
        return copy(lootTables);
    }

    /** Copies the tables and their bytes. */
    private static Map<String, byte[]> copy(Map<String, byte[]> tables) {
        return tables.entrySet().stream()
                .collect(
                        Collectors.toUnmodifiableMap(
                                Map.Entry::getKey, entry -> entry.getValue().clone()));
    }
}
