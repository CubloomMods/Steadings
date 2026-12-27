package com.steadings.features.resident.domain.entities;

import static com.steadings.core.constants.Constants.Resident.FOREVER;

import com.steadings.core.constants.Enums.GrudgeStance;
import java.util.UUID;

/** What a reaction told a slot's residents to do about one player; a replacement remembers it. */
public record GrudgeEntity(
        UUID player,
        GrudgeStance stance,
        /** The game time it ends at, or FOREVER. */
        long until,
        /** Whether the chase may leave the home radius. */
        boolean ignoreHome) {

    /** Whether the grudge still holds at a game time. */
    public boolean active(long now) {
        return until == FOREVER || until > now;
    }
}
