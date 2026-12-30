package com.steadings.features.landmark.domain.states;

import com.steadings.features.anchor.domain.entities.RealAnchorEntity;
import com.steadings.features.landmark.domain.entities.GuardedAreaEntity;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.shared.domain.entities.PointEntity;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** The landmarks of one dimension, findable by type and by anchor chunk. */
public final class LandmarkIndexState {
    /** The landmarks by type, then by start chunk. */
    private final Map<String, Map<Long, LandmarkRecordEntity>> byType = new LinkedHashMap<>();

    /** The landmarks whose anchor is in each chunk. */
    private final Map<Long, List<LandmarkRecordEntity>> byAnchorChunk = new HashMap<>();

    /** Landmarks by each chunk that holds a resident position. */
    private final Map<Long, List<LandmarkRecordEntity>> byResidentChunk = new HashMap<>();

    /** Landmarks by each chunk their guarded area reaches into. */
    private final Map<Long, List<LandmarkRecordEntity>> byGuardedChunk = new HashMap<>();

    /** The chunks whose real anchors can be looked at. */
    private final Set<Long> loaded = new HashSet<>();

    /**
     * Anchors in the air, by their entity: they are followed wherever they are, whatever their
     * first chunk does.
     */
    private final Map<UUID, LandmarkRecordEntity> falling = new LinkedHashMap<>();

    /** Adds a landmark; false when it is already known, whose record is then kept. */
    public boolean register(LandmarkRecordEntity record) {
        if (byType.computeIfAbsent(record.type(), type -> new LinkedHashMap<>())
                        .putIfAbsent(record.startChunk(), record)
                != null) {
            return false;
        }
        record.anchor()
                .ifPresent(anchor ->
                        byAnchorChunk
                                .computeIfAbsent(anchor.chunk(), chunk -> new ArrayList<>(1))
                                .add(record));
        record.real()
                .flatMap(RealAnchorEntity::falling)
                .ifPresent(entity -> falling.put(entity, record));
        record.slots().stream()
                .map(slot -> slot.position().chunk())
                .distinct()
                .forEach(chunk ->
                        byResidentChunk
                                .computeIfAbsent(chunk, key -> new ArrayList<>(1))
                                .add(record));
        record.guarded().ifPresent(area -> guard(area, record));
        return true;
    }

    /** Files a landmark under every chunk its guarded area reaches into. */
    private void guard(GuardedAreaEntity area, LandmarkRecordEntity record) {
        for (int x = area.min().x() >> 4; x <= area.max().x() >> 4; x++) {
            for (int z = area.min().z() >> 4; z <= area.max().z() >> 4; z++) {
                byGuardedChunk
                        .computeIfAbsent(PointEntity.chunkKey(x, z), key -> new ArrayList<>(1))
                        .add(record);
            }
        }
    }

    /** Whether a standing landmark keeps monsters from spawning at a block. */
    public boolean guardedAt(PointEntity block) {
        for (LandmarkRecordEntity record : byGuardedChunk.getOrDefault(block.chunk(), List.of())) {
            if (!record.destroyed() && record.guarded().orElseThrow().contains(block)) return true;
        }
        return false;
    }

    /** The landmark of a type that starts in a chunk. */
    public Optional<LandmarkRecordEntity> get(String type, long startChunk) {
        return Optional.ofNullable(byType.getOrDefault(type, Map.of()).get(startChunk));
    }

    /**
     * The closest active landmark of a type, measured over the ground, no further than maxDistance
     * blocks.
     */
    public Optional<LandmarkRecordEntity> nearest(String type, int x, int z, int maxDistance) {
        LandmarkRecordEntity nearest = null;
        long best = (long) maxDistance * maxDistance;
        for (LandmarkRecordEntity record : byType.getOrDefault(type, Map.of()).values()) {
            long dx = record.position().x() - (long) x;
            long dz = record.position().z() - (long) z;
            // Ruled out before squaring: the squares of two points further apart than any int would
            // not fit a long.
            if (record.destroyed() || Math.abs(dx) > maxDistance || Math.abs(dz) > maxDistance)
                continue;
            long distance = dx * dx + dz * dz;
            if (distance <= best) {
                nearest = record;
                best = distance;
            }
        }
        return Optional.ofNullable(nearest);
    }

    /** The active landmarks whose anchor is in a chunk. */
    public List<LandmarkRecordEntity> anchoredIn(long chunk) {
        return byAnchorChunk.getOrDefault(chunk, List.of()).stream()
                .filter(record -> !record.destroyed())
                .toList();
    }

    /** The landmarks with a resident position in a chunk. */
    public List<LandmarkRecordEntity> withResidentsIn(long chunk) {
        return byResidentChunk.getOrDefault(chunk, List.of());
    }

    /** Destroys the landmarks anchored at a block and returns the ones newly destroyed. */
    public List<LandmarkRecordEntity> destroyAt(PointEntity block) {
        List<LandmarkRecordEntity> lost =
                anchoredIn(block.chunk()).stream()
                        .filter(record -> record.anchor().orElseThrow().equals(block))
                        .toList();
        lost.forEach(LandmarkRecordEntity::destroy);
        lost.forEach(record ->
                record.real().flatMap(RealAnchorEntity::falling).ifPresent(falling::remove));
        return lost;
    }

    /** Notes that a chunk is loaded. */
    public void chunkLoaded(long chunk) {
        loaded.add(chunk);
    }

    /** Notes that a chunk is no longer loaded. */
    public void chunkUnloaded(long chunk) {
        loaded.remove(chunk);
    }

    /**
     * The standing landmarks whose anchor is an ordinary block in a loaded chunk, which have to be
     * looked after. This costs no more than there are loaded chunks, however many landmarks there
     * have been.
     */
    public List<LandmarkRecordEntity> realLoaded() {
        Set<Long> chunks = loaded.size() < byAnchorChunk.size() ? loaded : byAnchorChunk.keySet();
        List<LandmarkRecordEntity> found = new ArrayList<>();
        for (long chunk : chunks) {
            if (!loaded.contains(chunk)) continue;
            for (LandmarkRecordEntity record : byAnchorChunk.getOrDefault(chunk, List.of())) {
                if (record.real().isPresent() && !record.destroyed()) found.add(record);
            }
        }
        return found;
    }

    /** Follows an anchor that has become a falling entity. */
    public void fall(LandmarkRecordEntity record, UUID entity, PointEntity at) {
        record.real().orElseThrow().fall(entity, at);
        falling.put(entity, record);
    }

    /** Ends the following of a falling anchor, once it is a block again. */
    public void land(LandmarkRecordEntity record) {
        record.real().orElseThrow().falling().ifPresent(falling::remove);
        record.real().orElseThrow().land();
    }

    /** The standing landmark whose anchor is this falling entity. */
    public Optional<LandmarkRecordEntity> falling(UUID entity) {
        return Optional.ofNullable(falling.get(entity)).filter(record -> !record.destroyed());
    }

    /**
     * The standing landmark whose anchor is an ordinary block that is at a position now. One that
     * is falling is not at the position it left, so whatever is there is nothing of its.
     */
    public Optional<LandmarkRecordEntity> realAt(PointEntity block) {
        return anchoredIn(block.chunk()).stream()
                .filter(record ->
                        record.real().filter(real -> real.falling().isEmpty()).isPresent()
                                && record.anchor().orElseThrow().equals(block))
                .findFirst();
    }

    /** The standing landmarks whose anchor is in the air. */
    public List<LandmarkRecordEntity> fallingAnchors() {
        return falling.values().stream().filter(record -> !record.destroyed()).toList();
    }

    /** Follows a real anchor that landed, which something may have pushed aside on the way down. */
    public void relocate(LandmarkRecordEntity record, PointEntity to) {
        PointEntity from = record.anchor().orElseThrow();
        List<LandmarkRecordEntity> there = byAnchorChunk.get(from.chunk());
        if (there != null) there.remove(record);
        record.moveAnchor(to);
        byAnchorChunk.computeIfAbsent(to.chunk(), chunk -> new ArrayList<>(1)).add(record);
    }

    /** Every landmark of the dimension. */
    public Collection<LandmarkRecordEntity> all() {
        return byType.values().stream().flatMap(records -> records.values().stream()).toList();
    }
}
