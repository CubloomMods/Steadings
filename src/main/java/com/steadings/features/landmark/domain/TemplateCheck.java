package com.steadings.features.landmark.domain;

import static com.steadings.core.constants.LandmarkConstants.MAX_HEIGHT;
import static com.steadings.core.constants.LandmarkConstants.MAX_WIDTH;

import com.steadings.features.anchor.domain.AnchorSettings;
import com.steadings.shared.Point;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * What a look into a template file found: its size and blocks, why it cannot be used, or what will
 * not work well.
 *
 * @param size how many blocks it measures along each axis
 * @param blocks the block id at each position the template holds, air included
 * @param keepable the positions whose own block can be the anchor
 */
public record TemplateCheck(
        Point size,
        Map<Point, String> blocks,
        Set<Point> keepable,
        Optional<String> problem,
        Optional<String> warning) {
    public TemplateCheck {
        blocks = Map.copyOf(blocks);
        keepable = Set.copyOf(keepable);
    }

    /** The size assumed where no real template is read: the largest a landmark can be. */
    private static final Point ANY_SIZE = new Point(MAX_WIDTH, MAX_HEIGHT, MAX_WIDTH);

    /** A usable template with no blocks listed. */
    public static TemplateCheck usable() {
        return new TemplateCheck(ANY_SIZE, Map.of(), Set.of(), Optional.empty(), Optional.empty());
    }

    /** This check for a template of the given size. */
    public TemplateCheck sized(Point measured) {
        return new TemplateCheck(measured, blocks, keepable, problem, warning);
    }

    /** This check for a template with these blocks. */
    public TemplateCheck holding(Map<Point, String> placed) {
        return new TemplateCheck(size, placed, keepable, problem, warning);
    }

    /** This check for a template where the blocks at these positions can be the anchor. */
    public TemplateCheck keeping(Set<Point> positions) {
        return new TemplateCheck(size, blocks, positions, problem, warning);
    }

    /** Why the block at the anchor's position cannot be kept as the anchor, if it cannot. */
    public Optional<String> keepProblem(AnchorSettings anchor, Optional<Point> at) {
        if (!anchor.keepsBlock()) return Optional.empty();
        return at.filter(point -> !keepable.contains(point))
                .map(point ->
                        "the block where the anchor goes cannot be kept, as it is air, a structure"
                                + " or jigsaw block, a liquid, part of a two-block thing such as a double chest, or differs"
                                + " between the template's palettes");
    }

    /** A template that cannot be used, and why. */
    public static TemplateCheck unusable(String problem) {
        return new TemplateCheck(
                ANY_SIZE, Map.of(), Set.of(), Optional.of(problem), Optional.empty());
    }

    /** A template that works but is so wide that parts may be lost. */
    public static TemplateCheck oversized(String warning) {
        return new TemplateCheck(
                ANY_SIZE, Map.of(), Set.of(), Optional.empty(), Optional.of(warning));
    }
}
