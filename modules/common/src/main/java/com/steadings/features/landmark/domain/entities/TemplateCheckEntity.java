package com.steadings.features.landmark.domain.entities;

import static com.steadings.core.constants.Constants.Landmark.ANY_SIZE;

import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.shared.domain.entities.PointEntity;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * What a look into a template file found: its size and blocks, why it cannot be used, or what will
 * not work well.
 */
public record TemplateCheckEntity(
        /** How many blocks it measures along each axis. */
        PointEntity size,
        /** The block id at each position the template holds, air included. */
        Map<PointEntity, String> blocks,
        /** The positions whose own block can be the anchor. */
        Set<PointEntity> keepable,
        Optional<String> problem,
        Optional<String> warning) {
    public TemplateCheckEntity {
        blocks = Map.copyOf(blocks);
        keepable = Set.copyOf(keepable);
    }

    /** A usable template with no blocks listed. */
    public static TemplateCheckEntity usable() {
        return new TemplateCheckEntity(
                ANY_SIZE, Map.of(), Set.of(), Optional.empty(), Optional.empty());
    }

    /** This check for a template of the given size. */
    public TemplateCheckEntity sized(PointEntity measured) {
        return new TemplateCheckEntity(measured, blocks, keepable, problem, warning);
    }

    /** This check for a template with these blocks. */
    public TemplateCheckEntity holding(Map<PointEntity, String> placed) {
        return new TemplateCheckEntity(size, placed, keepable, problem, warning);
    }

    /** This check for a template where the blocks at these positions can be the anchor. */
    public TemplateCheckEntity keeping(Set<PointEntity> positions) {
        return new TemplateCheckEntity(size, blocks, positions, problem, warning);
    }

    /** Why the block at the anchor's position cannot be kept as the anchor, if it cannot. */
    public Optional<String> keepProblem(AnchorSettingsEntity anchor, Optional<PointEntity> at) {
        if (!anchor.keepsBlock()) return Optional.empty();
        return at.filter(point -> !keepable.contains(point))
                .map(point ->
                        "the block where the anchor goes cannot be kept, as it is air, a structure"
                                + " or jigsaw block, a liquid, part of a two-block thing such as a double chest, or differs"
                                + " between the template's palettes");
    }

    /** A template that cannot be used, and why. */
    public static TemplateCheckEntity unusable(String problem) {
        return new TemplateCheckEntity(
                ANY_SIZE, Map.of(), Set.of(), Optional.of(problem), Optional.empty());
    }

    /** A template that works but is so wide that parts may be lost. */
    public static TemplateCheckEntity oversized(String warning) {
        return new TemplateCheckEntity(
                ANY_SIZE, Map.of(), Set.of(), Optional.empty(), Optional.of(warning));
    }
}
