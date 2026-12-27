package com.steadings.features.anchor.domain.states;

import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.LongPredicate;

/**
 * Where the anchors with settings are, by dimension and position, as one side of the game knows.
 */
public final class RealSpotState {
    /** The spots the server's landmarks have. */
    public static final RealSpotState SERVER = new RealSpotState();

    /** The spots the server has told this client of. */
    public static final RealSpotState CLIENT = new RealSpotState();

    /** The spots of each dimension, replaced as a whole so any thread may read them. */
    private volatile Map<Object, Map<Long, AnchorSettingsEntity>> spots = Map.of();

    /** Whether there is none anywhere, which is all that most of the game needs to hear. */
    public boolean none() {
        return spots.isEmpty();
    }

    /** What the anchor at a position asks for, or null for no anchor there. */
    public AnchorSettingsEntity at(Object dimension, long pos) {
        Map<Long, AnchorSettingsEntity> there = spots.get(dimension);
        return there == null ? null : there.get(pos);
    }

    /** The spots of one dimension. */
    public Map<Long, AnchorSettingsEntity> in(Object dimension) {
        return spots.getOrDefault(dimension, Map.of());
    }

    /** Replaces what a dimension holds and returns the positions that changed. */
    public Set<Long> set(Object dimension, Map<Long, AnchorSettingsEntity> positions) {
        Set<Long> changed = differing(in(dimension), positions);
        if (changed.isEmpty()) return changed;
        Map<Object, Map<Long, AnchorSettingsEntity>> next = new HashMap<>(spots);
        if (positions.isEmpty()) next.remove(dimension);
        else next.put(dimension, Map.copyOf(positions));
        spots = Map.copyOf(next);
        return changed;
    }

    /**
     * As {@link #set}, for the part of a dimension that {@code part} accepts, such as a chunk a
     * client is told of. {@code positions} is what is in that part now.
     */
    public Set<Long> replace(
            Object dimension, LongPredicate part, Map<Long, AnchorSettingsEntity> positions) {
        Map<Long, AnchorSettingsEntity> there = in(dimension);
        if (positions.isEmpty() && there.keySet().stream().noneMatch(part::test))
            return Set.of(); // Most chunks have none.
        Map<Long, AnchorSettingsEntity> next = new HashMap<>(there);
        next.keySet().removeIf(part::test);
        next.putAll(positions);
        return set(dimension, next);
    }

    /** Forgets every spot. */
    public void clear() {
        spots = Map.of();
    }

    /** The positions whose settings differ between two maps. */
    private static Set<Long> differing(
            Map<Long, AnchorSettingsEntity> before, Map<Long, AnchorSettingsEntity> after) {
        Set<Long> changed = new HashSet<>(before.keySet());
        changed.addAll(after.keySet());
        changed.removeIf(pos -> Objects.equals(before.get(pos), after.get(pos)));
        return changed;
    }
}
