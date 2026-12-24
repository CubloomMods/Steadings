package com.steadings.features.resident.domain;

import java.util.Optional;

/** A kind of damage a resident can be protected from, told apart by who is responsible for it. */
public enum Protection {
    HOSTILE_MOBS,
    PLAYERS,
    ENVIRONMENT;

    /**
     * Damage by another living thing that is neither a player nor a hostile mob (a wolf, a golem, a
     * bee) is none of these.
     *
     * @param byPlayer a player is responsible, directly or through a projectile or explosion
     * @param byEnemy a mob Minecraft marks as an enemy is responsible
     * @param byLiving any living entity is responsible
     */
    public static Optional<Protection> against(
            boolean byPlayer, boolean byEnemy, boolean byLiving) {
        if (byPlayer) return Optional.of(PLAYERS);
        if (byEnemy) return Optional.of(HOSTILE_MOBS);
        return byLiving ? Optional.empty() : Optional.of(ENVIRONMENT);
    }
}
