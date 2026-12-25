package com.steadings.features.real;

import com.steadings.features.anchor.domain.AnchorSettings;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.LongPredicate;

/**
 * Where real anchors stand that the mixins have to know of, by dimension. The server's are what its
 * landmarks say, a client's what it was last told; both can live in one game. It is asked very
 * often and from several threads, so it is only ever replaced, never changed.
 */
public final class RealSpots {
    /** The spots the server's landmarks have. */
    public static final RealSpots SERVER = new RealSpots();

    /** The spots the server has told this client of. */
    public static final RealSpots CLIENT = new RealSpots();

    private volatile Map<Object, Map<Long, AnchorSettings>> spots = Map.of();

    /** Whether there is none anywhere, which is all that most of the game needs to hear. */
    public boolean none() {
        return spots.isEmpty();
    }

    /**
     * @return what is at a position, null for nothing
     */
    public AnchorSettings at(Object dimension, long pos) {
        Map<Long, AnchorSettings> there = spots.get(dimension);
        return there == null ? null : there.get(pos);
    }

    /** The spots of one dimension. */
    public Map<Long, AnchorSettings> in(Object dimension) {
        return spots.getOrDefault(dimension, Map.of());
    }

    /**
     * @return the positions that are no longer as they were
     */
    public Set<Long> set(Object dimension, Map<Long, AnchorSettings> positions) {
        Set<Long> changed = differing(in(dimension), positions);
        if (changed.isEmpty()) return changed;
        Map<Object, Map<Long, AnchorSettings>> next = new HashMap<>(spots);
        if (positions.isEmpty()) next.remove(dimension);
        else next.put(dimension, Map.copyOf(positions));
        spots = Map.copyOf(next);
        return changed;
    }

    /**
     * As {@link #set}, for one part of a dimension only, such as a chunk, as a client is told of
     * it.
     *
     * @param part whether a position belongs to that part
     * @param positions what is in that part now
     */
    public Set<Long> replace(
            Object dimension, LongPredicate part, Map<Long, AnchorSettings> positions) {
        Map<Long, AnchorSettings> there = in(dimension);
        if (positions.isEmpty() && there.keySet().stream().noneMatch(part::test))
            return Set.of(); // Most chunks have none.
        Map<Long, AnchorSettings> next = new HashMap<>(there);
        next.keySet().removeIf(part::test);
        next.putAll(positions);
        return set(dimension, next);
    }

    /** Forgets every spot. */
    public void clear() {
        spots = Map.of();
    }

    private static Set<Long> differing(
            Map<Long, AnchorSettings> before, Map<Long, AnchorSettings> after) {
        Set<Long> changed = new HashSet<>(before.keySet());
        changed.addAll(after.keySet());
        changed.removeIf(pos -> Objects.equals(before.get(pos), after.get(pos)));
        return changed;
    }
}
