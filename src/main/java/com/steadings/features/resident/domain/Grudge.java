package com.steadings.features.resident.domain;

import com.steadings.core.constants.GrudgeStance;
import java.util.UUID;

/**
 * What a reaction told the residents of a slot to do about one player. It belongs to the slot, so a
 * replacement remembers.
 *
 * @param until the game time it ends at, or FOREVER
 * @param ignoreHome the chase may leave the home radius
 */
public record Grudge(UUID player, GrudgeStance stance, long until, boolean ignoreHome) {
    public static final long FOREVER = -1;

    public boolean active(long now) {
        return until == FOREVER || until > now;
    }
}
