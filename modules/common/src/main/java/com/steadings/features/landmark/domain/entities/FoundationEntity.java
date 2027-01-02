package com.steadings.features.landmark.domain.entities;

import static com.steadings.core.constants.Constants.Generation.MAX_FOUNDATION;

import com.steadings.core.constants.Enums.FoundationStyle;
import java.util.List;

/** What goes into the gap under a landmark's building. */
public record FoundationEntity(
        FoundationStyle style,
        /** The deepest gap that is filled. */
        int depth,
        /** Blocks the ground drops for each block out from the walls; 0 for no slope. */
        int slope,
        /** Block ids mixed in place of the ground's own, empty for the ground's own. */
        List<String> blocks) {
    /** What a landmark file that says nothing gets. */
    public static final FoundationEntity DEFAULT =
            new FoundationEntity(FoundationStyle.NATURAL, MAX_FOUNDATION, 1, List.of());

    public FoundationEntity {
        blocks = List.copyOf(blocks);
    }

    /** This foundation with other blocks. */
    public FoundationEntity withBlocks(List<String> changed) {
        return new FoundationEntity(style, depth, slope, changed);
    }
}
