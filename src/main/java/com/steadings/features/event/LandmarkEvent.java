package com.steadings.features.event;

import com.steadings.features.instance.Point;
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
        Kind kind,
        String dimension,
        String type,
        long startChunk,
        Optional<ResidentRef> resident,
        Optional<UUID> player,
        boolean afterDestruction,
        int depth) {
    /** Something the game did by itself. */
    public LandmarkEvent(
            Kind kind,
            String dimension,
            String type,
            long startChunk,
            Optional<ResidentRef> resident,
            Optional<UUID> player,
            boolean afterDestruction) {
        this(kind, dimension, type, startChunk, resident, player, afterDestruction, 0);
    }

    LandmarkEvent causedAt(int depth) {
        return new LandmarkEvent(
                kind, dimension, type, startChunk, resident, player, afterDestruction, depth);
    }

    public enum Kind {
        /** A player damaged a resident. Every damaging hit is its own event. */
        ATTACKED,
        /** A resident died, once for each entity that held the slot. */
        DIED,
        /** The landmark's anchor was removed, once for each landmark. */
        DESTROYED;

        /**
         * Whether the event records a lasting change, which must be saved before anyone acts on it.
         */
        public boolean durable() {
            return this != ATTACKED;
        }
    }

    /**
     * @param slot the slot's name, which several markers may share
     * @param marker the marker that tells this slot from the others
     * @param entity who stood in the slot when this happened
     */
    public record ResidentRef(String slot, Point marker, UUID entity) {}
}
