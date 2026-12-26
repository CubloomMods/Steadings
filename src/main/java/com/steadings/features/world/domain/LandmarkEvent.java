package com.steadings.features.world.domain;

import com.steadings.core.constants.Enums.LandmarkEventKind;
import com.steadings.shared.Point;
import java.util.Optional;
import java.util.UUID;

/**
 * Something that happened to a generated landmark, as values only. The dimension, type and start
 * chunk identify the landmark.
 *
 * @param resident the resident it happened to; absent for the landmark itself
 * @param player who is responsible, when that is known for certain; they may be offline by the time
 *     the event arrives
 * @param afterDestruction whether the landmark was already destroyed when this was noticed; asking
 *     the landmark at delivery would get a hit wrong that came with the blast that took the anchor
 * @param depth how many reactions led to this one: 0 for what the game did by itself
 */
public record LandmarkEvent(
        LandmarkEventKind kind,
        String dimension,
        String type,
        long startChunk,
        Optional<ResidentRef> resident,
        Optional<UUID> player,
        boolean afterDestruction,
        int depth) {
    /** Something the game did by itself. */
    public LandmarkEvent(
            LandmarkEventKind kind,
            String dimension,
            String type,
            long startChunk,
            Optional<ResidentRef> resident,
            Optional<UUID> player,
            boolean afterDestruction) {
        this(kind, dimension, type, startChunk, resident, player, afterDestruction, 0);
    }

    /** This event, marked as caused by that many reactions in a row. */
    public LandmarkEvent causedAt(int depth) {
        return new LandmarkEvent(
                kind, dimension, type, startChunk, resident, player, afterDestruction, depth);
    }

    /**
     * @param slot the slot's name, which several positions may share
     * @param position the position that tells this slot from the others
     * @param entity who stood in the slot when this happened
     */
    public record ResidentRef(String slot, Point position, UUID entity) {}
}
