package com.steadings.features.landmark.domain.entities;

import com.steadings.core.constants.Enums.LandmarkEventKind;
import java.util.Optional;
import java.util.UUID;

/**
 * Something that happened to a generated landmark, as values only. The dimension, type and start
 * chunk identify the landmark.
 */
public record LandmarkEventEntity(
        LandmarkEventKind kind,
        String dimension,
        String type,
        long startChunk,
        /** The resident it happened to; absent for the landmark itself. */
        Optional<ResidentRefEntity> resident,
        /** Who is responsible, when certain; maybe offline by the time it arrives. */
        Optional<UUID> player,
        /**
         * Whether the landmark was destroyed when noticed; asking at delivery would be wrong after
         * a blast.
         */
        boolean afterDestruction,
        /** How many reactions led to this one: 0 for what the game did by itself. */
        int depth) {
    /** Something the game did by itself. */
    public LandmarkEventEntity(
            LandmarkEventKind kind,
            String dimension,
            String type,
            long startChunk,
            Optional<ResidentRefEntity> resident,
            Optional<UUID> player,
            boolean afterDestruction) {
        this(kind, dimension, type, startChunk, resident, player, afterDestruction, 0);
    }

    /** This event, marked as caused by that many reactions in a row. */
    public LandmarkEventEntity causedAt(int depth) {
        return new LandmarkEventEntity(
                kind, dimension, type, startChunk, resident, player, afterDestruction, depth);
    }
}
