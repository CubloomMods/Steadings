package com.steadings.resident;

import com.steadings.instance.Point;

import java.util.Optional;
import java.util.UUID;

/**
 * One resident marker of one generated landmark. It is identified by its marker, not by whoever stands in it. It is waiting for a spawn,
 * occupied, or empty for good.
 */
public final class ResidentSlot {
    /** The due time of a slot that waits for nothing. */
    public static final long NOTHING_DUE = -1;
    private static final long TICKS_PER_SECOND = 20;

    private final String name;
    private final Point marker;
    private final int rotation;
    private final Resident resident;
    /** The last one to stand here; kept after death, because a mob can turn into another as it dies. */
    private UUID occupant;
    private boolean alive;
    private long due;

    /** A new slot, due at once. */
    public ResidentSlot(String name, Point marker, int rotation, Resident resident) {
        this(name, marker, rotation, resident, Optional.empty(), false, 0);
    }

    /** A saved slot. */
    public ResidentSlot(String name, Point marker, int rotation, Resident resident, Optional<UUID> occupant, boolean alive, long due) {
        this.name = name;
        this.marker = marker;
        this.rotation = rotation;
        this.resident = resident;
        this.occupant = occupant.orElse(null);
        this.alive = alive;
        this.due = due;
    }

    public String name() {
        return name;
    }

    public Point marker() {
        return marker;
    }

    /** Quarter turns clockwise, as the landmark was placed. */
    public int rotation() {
        return rotation;
    }

    public Resident resident() {
        return resident;
    }

    public Optional<UUID> occupant() {
        return Optional.ofNullable(occupant);
    }

    public boolean alive() {
        return alive;
    }

    /** The game time from which a resident may spawn, or NOTHING_DUE. */
    public long due() {
        return due;
    }

    public boolean pending() {
        return due != NOTHING_DUE;
    }

    /** Whether a resident may spawn now. */
    public boolean readyAt(long now) {
        return pending() && due <= now;
    }

    public void spawned(UUID resident) {
        occupant = resident;
        alive = true;
        due = NOTHING_DUE;
    }

    /** The game or a mod would not have the resident: try again after the respawn delay, if there is one. */
    public void refused(long now) {
        due = afterDelay(now);
    }

    /** @return whether this was the death of the one standing here */
    public boolean died(UUID who, long now, boolean mayRespawn) {
        if (!alive || !who.equals(occupant)) return false;
        alive = false;
        due = mayRespawn ? afterDelay(now) : NOTHING_DUE;
        return true;
    }

    /**
     * A conversion can follow the death of the one converting. If the outcome then did not join the world, the death was final. A living
     * resident's outcome is not asked about, because the game may announce it before adding it.
     *
     * @return whether the one who turned into another was this slot's resident, who now lives on as the outcome
     */
    public boolean converted(UUID from, UUID to, boolean outcomeInWorld) {
        if (!from.equals(occupant) || (!alive && !outcomeInWorld)) return false;
        spawned(to);
        return true;
    }

    public void cancel() {
        due = NOTHING_DUE;
    }

    private long afterDelay(long now) {
        return resident.respawnSeconds().map(seconds -> now + seconds * TICKS_PER_SECOND).orElse(NOTHING_DUE);
    }
}
