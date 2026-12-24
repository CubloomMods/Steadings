package com.steadings.quicksand;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Where real anchors that are quicksand stand, by dimension. The server's are what its landmarks say, a client's what it was last
 * told; both can live in one game. It is asked very often and from several threads, so it is only ever replaced, never changed.
 */
public final class QuicksandSpots {
    public static final QuicksandSpots SERVER = new QuicksandSpots();
    public static final QuicksandSpots CLIENT = new QuicksandSpots();

    private volatile Map<Object, Set<Long>> spots = Map.of();

    /** Whether there is none anywhere, which is all that most of the game needs to hear. */
    public boolean none() {
        return spots.isEmpty();
    }

    public boolean at(Object dimension, long pos) {
        Set<Long> there = spots.get(dimension);
        return there != null && there.contains(pos);
    }

    public Set<Long> in(Object dimension) {
        return spots.getOrDefault(dimension, Set.of());
    }

    /** @return whether that changed anything */
    public boolean set(Object dimension, Set<Long> positions) {
        if (in(dimension).equals(positions)) return false;
        Map<Object, Set<Long>> changed = new HashMap<>(spots);
        if (positions.isEmpty()) changed.remove(dimension);
        else changed.put(dimension, Set.copyOf(positions));
        spots = Map.copyOf(changed);
        return true;
    }

    /** Forgets every other dimension in the same step, as a client does when told of the one it is in. */
    public void only(Object dimension, Set<Long> positions) {
        spots = positions.isEmpty() ? Map.of() : Map.of(dimension, Set.copyOf(positions));
    }

    public void clear() {
        spots = Map.of();
    }
}
