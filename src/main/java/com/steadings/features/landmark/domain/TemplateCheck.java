package com.steadings.features.landmark.domain;

import static com.steadings.core.constants.LandmarkConstants.ANCHOR;

import com.steadings.shared.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * What a look into a template file found: the resident slots it marks, its marked loot containers,
 * why it cannot be used, or what will not work well.
 *
 * @param size how many blocks it measures along each axis
 * @param blocks the block id at each position that is not air
 * @param containers block ids by what follows "steadings:" in the containers' names
 */
public record TemplateCheck(
        Set<String> slots,
        Point size,
        Map<Point, String> blocks,
        Map<String, Set<String>> containers,
        Optional<String> problem,
        Optional<String> warning) {
    public TemplateCheck {
        slots = Set.copyOf(slots);
        blocks = Map.copyOf(blocks);
        containers =
                containers.entrySet().stream()
                        .collect(
                                Collectors.toUnmodifiableMap(
                                        Map.Entry::getKey, entry -> Set.copyOf(entry.getValue())));
    }

    /** The size assumed where no real template is read: the largest a landmark can be. */
    private static final Point ANY_SIZE = new Point(240, 384, 240);

    /** A usable template with these resident slots and no loot containers. */
    public static TemplateCheck usable(Set<String> slots) {
        return usable(slots, Map.of());
    }

    /** A usable template with its resident slots and marked containers. */
    public static TemplateCheck usable(Set<String> slots, Map<String, Set<String>> containers) {
        return new TemplateCheck(
                slots, ANY_SIZE, Map.of(), containers, Optional.empty(), Optional.empty());
    }

    /** What the template still carries from 0.3.0, each as the end of a sentence about it. */
    public List<String> leftovers() {
        List<String> leftovers = new ArrayList<>();
        new TreeSet<>(slots)
                .forEach(slot ->
                        leftovers.add(
                                "has a marker for '"
                                        + slot
                                        + "', which does nothing: give the position with \"at\""));
        new TreeSet<>(containers.keySet())
                .forEach(name ->
                        leftovers.add(
                                "has a container named for loot '"
                                        + name
                                        + "', which does nothing: give its position with \"at\""));
        if (blocks.containsValue(ANCHOR))
            leftovers.add(
                    "has a placed anchor block, which does nothing: give the position with"
                            + " \"anchor\": {\"at\": ...}");
        return leftovers;
    }

    /** This check for a template of the given size. */
    public TemplateCheck sized(Point measured) {
        return new TemplateCheck(slots, measured, blocks, containers, problem, warning);
    }

    /** This check for a template with these blocks. */
    public TemplateCheck holding(Map<Point, String> placed) {
        return new TemplateCheck(slots, size, placed, containers, problem, warning);
    }

    /** A template that cannot be used, and why. */
    public static TemplateCheck unusable(String problem) {
        return new TemplateCheck(
                Set.of(), ANY_SIZE, Map.of(), Map.of(), Optional.of(problem), Optional.empty());
    }

    /** A template that works but is so wide that parts may be lost. */
    public static TemplateCheck oversized(
            Set<String> slots, Map<String, Set<String>> containers, String warning) {
        return new TemplateCheck(
                slots, ANY_SIZE, Map.of(), containers, Optional.empty(), Optional.of(warning));
    }
}
