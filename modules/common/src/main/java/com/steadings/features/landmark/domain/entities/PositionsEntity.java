package com.steadings.features.landmark.domain.entities;

import com.steadings.shared.domain.entities.PointEntity;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Where things go in one building, counted from the template's corner and before it is turned. */
public record PositionsEntity(
        /** The places of each resident slot, by slot name. */
        Map<String, List<PointEntity>> residents,
        /** The containers that get each loot table, by the name in "loot". */
        Map<String, List<PointEntity>> loot,
        /** Where the anchor goes, if the building has one. */
        Optional<PointEntity> anchor) {
    /** A building with nothing placed in it. */
    public static final PositionsEntity NONE =
            new PositionsEntity(Map.of(), Map.of(), Optional.empty());

    public PositionsEntity {
        residents = copy(residents);
        loot = copy(loot);
    }

    /**
     * Why these positions do not suit a building of a size with these blocks, if they do not. An
     * unknown set of blocks, when empty, is not checked for holes.
     */
    public Optional<String> problem(PointEntity size, Set<PointEntity> blocks) {
        Stream<String> outside =
                Stream.concat(
                        Stream.concat(
                                outside("resident", residents, size), outside("loot", loot, size)),
                        anchor.stream()
                                .filter(point -> !within(point, size))
                                .map(point -> "the anchor is at " + describe(point, size)));
        return outside.findFirst()
                .or(() ->
                        // Where a template holds no block at all the ground stays, and the landmark
                        // would count as destroyed at once.
                        anchor.filter(point -> !blocks.isEmpty() && !blocks.contains(point))
                                .map(point -> "the template has no block where the anchor goes"));
    }

    /** Each position of one kind that lies outside the building, worded. */
    private static Stream<String> outside(
            String kind, Map<String, List<PointEntity>> places, PointEntity size) {
        return new TreeMap<>(places)
                .entrySet().stream()
                        .flatMap(entry ->
                                entry.getValue().stream()
                                        .filter(point -> !within(point, size))
                                        .map(point ->
                                                kind
                                                        + " '"
                                                        + entry.getKey()
                                                        + "' is at "
                                                        + describe(point, size)));
    }

    /** Whether a position is a block of a building of this size. */
    private static boolean within(PointEntity point, PointEntity size) {
        return point.x() < size.x() && point.y() < size.y() && point.z() < size.z();
    }

    /** A position and the size it does not fit in, for a message. */
    private static String describe(PointEntity point, PointEntity size) {
        return "["
                + point.x()
                + ", "
                + point.y()
                + ", "
                + point.z()
                + "], outside its size "
                + size.x()
                + "x"
                + size.y()
                + "x"
                + size.z();
    }

    /** A copy that cannot be changed, lists included. */
    private static Map<String, List<PointEntity>> copy(Map<String, List<PointEntity>> places) {
        return places.entrySet().stream()
                .collect(
                        Collectors.toUnmodifiableMap(
                                Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));
    }
}
