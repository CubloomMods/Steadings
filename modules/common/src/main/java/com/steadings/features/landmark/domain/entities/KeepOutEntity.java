package com.steadings.features.landmark.domain.entities;

import static com.steadings.core.constants.Constants.Generation.LAKE_MARGIN;
import static com.steadings.core.constants.Constants.Generation.ORE_MARGIN;
import static com.steadings.core.constants.Constants.Generation.SPRING_MARGIN;

import com.steadings.core.constants.Enums.KeepOut;
import java.util.Optional;
import java.util.Set;

/** What of world generation a landmark keeps out, and how far from its building. */
public record KeepOutEntity(
        /** What may not get in. */
        Set<KeepOut> kinds,
        /** Blocks kept clear around the building for every kind, or empty for each kind's own. */
        Optional<Integer> margin) {
    /** What a landmark file that says nothing gets. */
    public static final KeepOutEntity DEFAULT =
            new KeepOutEntity(Set.of(KeepOut.values()), Optional.empty());

    public KeepOutEntity {
        kinds = Set.copyOf(kinds);
    }

    /** Whether one kind is kept out. */
    public boolean keeps(KeepOut kind) {
        return kinds.contains(kind);
    }

    /** Blocks kept clear around the building against one kind. */
    public int marginOf(KeepOut kind) {
        return margin.orElseGet(() ->
                switch (kind) {
                    case ORES -> ORE_MARGIN;
                    case SPRINGS -> SPRING_MARGIN;
                    case LAKES -> LAKE_MARGIN;
                });
    }
}
