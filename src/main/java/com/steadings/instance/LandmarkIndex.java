package com.steadings.instance;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** The landmarks of one dimension, indexed by identity, anchor and marker. A query looks only at the landmarks of the type asked for. */
public final class LandmarkIndex {
    private final Map<String, Map<Long, LandmarkRecord>> byType = new LinkedHashMap<>();
    private final Map<Long, List<LandmarkRecord>> byAnchorChunk = new HashMap<>();

    private final Map<Long, List<LandmarkRecord>> byMarkerChunk = new HashMap<>();
    private final List<LandmarkRecord> real = new ArrayList<>();
    /** Anchors in the air, by their entity: they are followed wherever they are, whatever their first chunk does. */
    private final Map<UUID, LandmarkRecord> falling = new LinkedHashMap<>();

    /** @return false when this landmark is already known; what is known about it is kept */
    public boolean register(LandmarkRecord record) {
        if (byType.computeIfAbsent(record.type(), type -> new LinkedHashMap<>()).putIfAbsent(record.startChunk(), record) != null) {
            return false;
        }
        record.anchor().ifPresent(anchor -> byAnchorChunk.computeIfAbsent(anchor.chunk(), chunk -> new ArrayList<>(1)).add(record));
        if (record.real().isPresent()) real.add(record);
        record.real().flatMap(RealAnchor::falling).ifPresent(entity -> falling.put(entity, record));
        record.slots().stream().map(slot -> slot.marker().chunk()).distinct()
                .forEach(chunk -> byMarkerChunk.computeIfAbsent(chunk, key -> new ArrayList<>(1)).add(record));
        return true;
    }

    public Optional<LandmarkRecord> get(String type, long startChunk) {
        return Optional.ofNullable(byType.getOrDefault(type, Map.of()).get(startChunk));
    }

    /** The closest active landmark of a type, measured over the ground, no further than maxDistance blocks. */
    public Optional<LandmarkRecord> nearest(String type, int x, int z, int maxDistance) {
        LandmarkRecord nearest = null;
        long best = (long) maxDistance * maxDistance;
        for (LandmarkRecord record : byType.getOrDefault(type, Map.of()).values()) {
            long dx = record.position().x() - (long) x;
            long dz = record.position().z() - (long) z;
            // Ruled out before squaring: the squares of two points further apart than any int would not fit a long.
            if (record.destroyed() || Math.abs(dx) > maxDistance || Math.abs(dz) > maxDistance) continue;
            long distance = dx * dx + dz * dz;
            if (distance <= best) {
                nearest = record;
                best = distance;
            }
        }
        return Optional.ofNullable(nearest);
    }

    /** The active landmarks whose anchor is in a chunk. */
    public List<LandmarkRecord> anchoredIn(long chunk) {
        return byAnchorChunk.getOrDefault(chunk, List.of()).stream().filter(record -> !record.destroyed()).toList();
    }

    /** The landmarks with a resident marker in a chunk. */
    public List<LandmarkRecord> markedIn(long chunk) {
        return byMarkerChunk.getOrDefault(chunk, List.of());
    }

    /** @return the landmarks that the loss of this block destroyed just now */
    public List<LandmarkRecord> destroyAt(Point block) {
        List<LandmarkRecord> lost = anchoredIn(block.chunk()).stream()
                .filter(record -> record.anchor().orElseThrow().equals(block)).toList();
        lost.forEach(LandmarkRecord::destroy);
        lost.forEach(record -> record.real().flatMap(RealAnchor::falling).ifPresent(falling::remove));
        return lost;
    }

    /** The standing landmarks whose anchor is an ordinary block, which have to be looked after. */
    public List<LandmarkRecord> realAnchored() {
        return real.stream().filter(record -> !record.destroyed()).toList();
    }

    public void fall(LandmarkRecord record, UUID entity, Point at) {
        record.real().orElseThrow().fall(entity, at);
        falling.put(entity, record);
    }

    public void land(LandmarkRecord record) {
        record.real().orElseThrow().falling().ifPresent(falling::remove);
        record.real().orElseThrow().land();
    }

    /** The standing landmark whose anchor is this falling entity. */
    public Optional<LandmarkRecord> falling(UUID entity) {
        return Optional.ofNullable(falling.get(entity)).filter(record -> !record.destroyed());
    }

    /** The standing landmarks whose anchor is in the air. */
    public List<LandmarkRecord> fallingAnchors() {
        return falling.values().stream().filter(record -> !record.destroyed()).toList();
    }

    /** Follows a real anchor that landed, which something may have pushed aside on the way down. */
    public void relocate(LandmarkRecord record, Point to) {
        Point from = record.anchor().orElseThrow();
        List<LandmarkRecord> there = byAnchorChunk.get(from.chunk());
        if (there != null) there.remove(record);
        record.moveAnchor(to);
        byAnchorChunk.computeIfAbsent(to.chunk(), chunk -> new ArrayList<>(1)).add(record);
    }

    public Collection<LandmarkRecord> all() {
        return byType.values().stream().flatMap(records -> records.values().stream()).toList();
    }
}
