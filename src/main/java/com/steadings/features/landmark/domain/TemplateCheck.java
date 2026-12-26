package com.steadings.features.landmark.domain;

import com.steadings.shared.Point;
import java.util.Map;
import java.util.Optional;

/**
 * What a look into a template file found: its size and blocks, why it cannot be used, or what will
 * not work well.
 *
 * @param size how many blocks it measures along each axis
 * @param blocks the block id at each position the template holds, air included
 */
public record TemplateCheck(
        Point size, Map<Point, String> blocks, Optional<String> problem, Optional<String> warning) {
    public TemplateCheck {
        blocks = Map.copyOf(blocks);
    }

    /** The size assumed where no real template is read: the largest a landmark can be. */
    private static final Point ANY_SIZE = new Point(240, 384, 240);

    /** A usable template with no blocks listed. */
    public static TemplateCheck usable() {
        return new TemplateCheck(ANY_SIZE, Map.of(), Optional.empty(), Optional.empty());
    }

    /** This check for a template of the given size. */
    public TemplateCheck sized(Point measured) {
        return new TemplateCheck(measured, blocks, problem, warning);
    }

    /** This check for a template with these blocks. */
    public TemplateCheck holding(Map<Point, String> placed) {
        return new TemplateCheck(size, placed, problem, warning);
    }

    /** A template that cannot be used, and why. */
    public static TemplateCheck unusable(String problem) {
        return new TemplateCheck(ANY_SIZE, Map.of(), Optional.of(problem), Optional.empty());
    }

    /** A template that works but is so wide that parts may be lost. */
    public static TemplateCheck oversized(String warning) {
        return new TemplateCheck(ANY_SIZE, Map.of(), Optional.empty(), Optional.of(warning));
    }
}
