package com.steadings.features.reaction.domain.caches;

import static com.steadings.core.constants.Constants.Reaction.MAX_SPAWN_TRIES;

import com.steadings.shared.domain.entities.PointEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The places to try around a centre, nearest first, sorted once for each area. */
public final class SpawnOrderCache {
    /** Orders already worked out; a landmark file's bounds allow only a few hundred. */
    private final Map<Long, List<PointEntity>> known = new HashMap<>();

    /**
     * Gives the offsets within a reach sideways and a height up or down, nearest first. No more
     * than are tried; each answer is kept and reused. Server thread only.
     */
    public List<PointEntity> nearest(int reach, int height) {
        return known.computeIfAbsent(((long) reach << 32) | height, key -> ordered(reach, height));
    }

    /** Sorts every offset of an area and keeps the nearest ones. */
    private static List<PointEntity> ordered(int reach, int height) {
        List<PointEntity> offsets = new ArrayList<>();
        for (int x = -reach; x <= reach; x++) {
            for (int y = -height; y <= height; y++) {
                for (int z = -reach; z <= reach; z++) offsets.add(new PointEntity(x, y, z));
            }
        }
        offsets.sort(Comparator.comparingLong(SpawnOrderCache::distance));
        return List.copyOf(offsets.subList(0, Math.min(MAX_SPAWN_TRIES, offsets.size())));
    }

    /** Gives the squared distance from the centre. */
    private static long distance(PointEntity offset) {
        return (long) offset.x() * offset.x()
                + (long) offset.y() * offset.y()
                + (long) offset.z() * offset.z();
    }
}
