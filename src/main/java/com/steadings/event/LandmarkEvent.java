package com.steadings.event;

import com.steadings.instance.Point;

import java.util.Optional;
import java.util.UUID;

/**
 * Something that happened to a generated landmark, as values only. The dimension, type and start chunk identify the landmark.
 *
 * @param resident the resident it happened to; absent for the landmark itself
 * @param player   who is responsible, when that is known for certain; they may be offline by the time the event arrives
 */
public record LandmarkEvent(Kind kind, String dimension, String type, long startChunk, Optional<ResidentRef> resident,
                            Optional<UUID> player) {
    public enum Kind {
        /** A player damaged a resident. Every damaging hit is its own event. */
        ATTACKED,
        /** A resident died, once for each entity that held the slot. */
        DIED,
        /** The landmark's anchor was removed, once for each landmark. */
        DESTROYED;

        /** Whether the event records a lasting change, which must be saved before anyone acts on it. */
        public boolean durable() {
            return this != ATTACKED;
        }
    }

    /**
     * @param slot   the slot's name, which several markers may share
     * @param marker the marker that tells this slot from the others
     * @param entity who stood in the slot when this happened
     */
    public record ResidentRef(String slot, Point marker, UUID entity) {}
}
