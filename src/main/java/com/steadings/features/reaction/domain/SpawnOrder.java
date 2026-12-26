package com.steadings.features.reaction.domain;

import static com.steadings.core.constants.ReactionConstants.MAX_SPAWN_TRIES;

import com.steadings.shared.Point;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The places around a centre where a reinforcement may appear, in the order they are tried. */
public final class SpawnOrder {
    /** Worked out once for each reach and height, which a landmark file limits to a few hundred. */
    private static final Map<Long, List<Point>> KNOWN = new ConcurrentHashMap<>();

    /** Only static methods. */
    private SpawnOrder() {}

    /**
     * Offsets from the centre within a reach sideways and a height up or down, nearest first, and
     * no more of them than are tried.
     */
    public static List<Point> nearest(int reach, int height) {
        return KNOWN.computeIfAbsent(((long) reach << 32) | height, key -> ordered(reach, height));
    }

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

    private static long distance(Point offset) {
        return (long) offset.x() * offset.x()
                + (long) offset.y() * offset.y()
                + (long) offset.z() * offset.z();
    }
}
