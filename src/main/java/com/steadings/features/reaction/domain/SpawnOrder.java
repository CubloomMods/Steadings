package com.steadings.features.reaction.domain;

import static com.steadings.core.constants.ReactionConstants.MAX_SPAWN_TRIES;

import com.steadings.shared.Point;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The places around a centre where a reinforcement may appear, in the order they are tried. */
public final class SpawnOrder {
    /** Orders already worked out; a landmark file's bounds allow only a few hundred. */
    private final Map<Long, List<Point>> known = new HashMap<>();

    /**
     * Gives the offsets within a reach sideways and a height up or down, nearest first. No more
     * than are tried; each answer is kept and reused. Server thread only.
     */
    public List<Point> nearest(int reach, int height) {
        return known.computeIfAbsent(((long) reach << 32) | height, key -> ordered(reach, height));
    }

    /** Sorts every offset of an area and keeps the nearest ones. */
    private static List<Point> ordered(int reach, int height) {
        List<Point> offsets = new ArrayList<>();
        for (int x = -reach; x <= reach; x++) {
            for (int y = -height; y <= height; y++) {
                for (int z = -reach; z <= reach; z++) offsets.add(new Point(x, y, z));
            }
        }
        offsets.sort(Comparator.comparingLong(SpawnOrder::distance));
        return List.copyOf(offsets.subList(0, Math.min(MAX_SPAWN_TRIES, offsets.size())));
    }

    /** Gives the squared distance from the centre. */
    private static long distance(Point offset) {
        return (long) offset.x() * offset.x()
                + (long) offset.y() * offset.y()
                + (long) offset.z() * offset.z();
    }
}
