package com.steadings.features.resident.domain.entities;

import static com.steadings.core.constants.Constants.Mod.TICKS_PER_SECOND;
import static com.steadings.core.constants.Constants.Resident.NOTHING_DUE;

import com.steadings.shared.domain.entities.PointEntity;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * One resident position of one generated landmark. It is identified by its position, not by whoever
 * stands in it. It is waiting for a spawn, occupied, or empty for good. One that has left is empty
 * for good, whoever still carries its mark.
 */
public final class ResidentSlotEntity {

    /** The slot's name. */
    private final String name;

    /** The block the resident spawns in and calls home. */
    private final PointEntity position;

    /** The quarter turns of its building. */
    private final int rotation;

    /** Who stands here. */
    private final ResidentEntity resident;

    /**
     * The last one to stand here; kept after death, because a mob can turn into another as it dies.
     */
    private Optional<UUID> occupant;

    /** Whether its resident is alive. */
    private boolean alive;

    /** The game time the next one is due. */
    private long due;

    /** Whether a reaction closed the slot for good. */
    private boolean departed;

    /** One per player: the newest wins. */
    private final Map<UUID, GrudgeEntity> grudges = new LinkedHashMap<>();

    /** A new slot, due at once. */
    public ResidentSlotEntity(
            String name, PointEntity position, int rotation, ResidentEntity resident) {
        this(name, position, rotation, resident, Optional.empty(), false, 0);
    }

    /** A saved slot. */
    public ResidentSlotEntity(
            String name,
            PointEntity position,
            int rotation,
            ResidentEntity resident,
            Optional<UUID> occupant,
            boolean alive,
            long due) {
        this.name = name;
        this.position = position;
        this.rotation = rotation;
        this.resident = resident;
        this.occupant = occupant;
        this.alive = alive;
        this.due = due;
    }

    /** The slot's name, which several positions may share. */
    public String name() {
        return name;
    }

    /** Where the slot's position is. */
    public PointEntity position() {
        return position;
    }

    /** Quarter turns clockwise, as the landmark was placed. */
    public int rotation() {
        return rotation;
    }

    /** Who the slot is for. */
    public ResidentEntity resident() {
        return resident;
    }

    /** The entity that holds the slot, or last held it. */
    public Optional<UUID> occupant() {
        return occupant;
    }

    /** Whether the occupant is alive as far as the landmark knows. */
    public boolean alive() {
        return alive;
    }

    /** The game time from which a resident may spawn, or NOTHING_DUE. */
    public long due() {
        return due;
    }

    /** Whether the slot waits for a resident to be spawned. */
    public boolean pending() {
        return due != NOTHING_DUE;
    }

    /** Whether a resident may spawn now. */
    public boolean readyAt(long now) {
        return pending() && due <= now;
    }

    /** Records the entity that now holds the slot. */
    public void spawned(UUID resident) {
        occupant = Optional.of(resident);
        alive = true;
        due = NOTHING_DUE;
    }

    /**
     * The game or a mod would not have the resident: try again after the respawn delay, if there is
     * one.
     */
    public void refused(long now) {
        due = afterDelay(now);
    }

    /**
     * Frees the slot when its occupant died, and returns whether this was the one standing here.
     */
    public boolean died(UUID who, long now, boolean mayRespawn) {
        if (!alive || !occupant.equals(Optional.of(who))) return false;
        alive = false;
        due = mayRespawn ? afterDelay(now) : NOTHING_DUE;
        return true;
    }

    /**
     * Moves the slot to what its resident turned into, and returns whether {@code from} was that
     * resident. A conversion can follow a death: the death was final if the outcome is not in the
     * world. A living resident's outcome is not asked about, as it may be announced early.
     */
    public boolean converted(UUID from, UUID to, boolean outcomeInWorld) {
        if (departed || !occupant.equals(Optional.of(from)) || (!alive && !outcomeInWorld))
            return false;
        spawned(to);
        return true;
    }

    /** Every grudge the slot holds. */
    public List<GrudgeEntity> grudges() {
        return grudges.isEmpty() ? List.of() : List.copyOf(grudges.values());
    }

    /** The grudge against one player. */
    public Optional<GrudgeEntity> grudge(UUID player) {
        return Optional.ofNullable(grudges.get(player));
    }

    /** Keeps a grudge, replacing an older one against the same player. */
    public void hold(GrudgeEntity grudge) {
        grudges.put(grudge.player(), grudge);
    }

    /** Drops what has run out, so that it does not pile up in the save. */
    public void forgetPastGrudges(long now) {
        grudges.values().removeIf(grudge -> !grudge.active(now));
    }

    /** Whether someone stands here or is still to come. */
    public boolean open() {
        return alive || pending();
    }

    /** Whether whoever stood here was made to leave. */
    public boolean departed() {
        return departed;
    }

    /** Closes the slot for good: nobody dies and nobody comes back. */
    public void depart() {
        departed = true;
        alive = false;
        due = NOTHING_DUE;
    }

    /** Returns a way to put back what reactions change, for when it cannot be saved. */
    public Runnable restorePoint() {
        Map<UUID, GrudgeEntity> grudgesNow = new LinkedHashMap<>(grudges);
        boolean departedNow = departed;
        boolean aliveNow = alive;
        long dueNow = due;
        return () -> {
            departed = departedNow;
            alive = aliveNow;
            due = dueNow;
            grudges.clear();
            grudges.putAll(grudgesNow);
        };
    }

    /** Cancels a waiting spawn. */
    public void cancel() {
        due = NOTHING_DUE;
    }

    /** The time the next resident is due after a death. */
    private long afterDelay(long now) {
        return resident.respawnSeconds()
                .map(seconds -> now + seconds * TICKS_PER_SECOND)
                .orElse(NOTHING_DUE);
    }
}
