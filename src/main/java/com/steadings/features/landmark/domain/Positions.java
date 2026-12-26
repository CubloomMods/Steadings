package com.steadings.features.landmark.domain;

import com.steadings.shared.Point;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Where things go in one building, counted from the template's corner and before it is turned.
 *
 * @param residents the places of each resident slot, by slot name
 * @param loot the containers that get each loot table, by the name in "loot"
 * @param anchor where the anchor goes, if the building has one
 */
public record Positions(
        Map<String, List<Point>> residents, Map<String, List<Point>> loot, Optional<Point> anchor) {
    /** A building with nothing placed in it. */
    public static final Positions NONE = new Positions(Map.of(), Map.of(), Optional.empty());

    public Positions {
        residents = copy(residents);
        loot = copy(loot);
    }

    private static Map<String, List<Point>> copy(Map<String, List<Point>> places) {
        return places.entrySet().stream()
                .collect(
                        Collectors.toUnmodifiableMap(
                                Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));
    }
}
