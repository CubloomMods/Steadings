package com.steadings.features.anchor.domain.entities;

import static com.steadings.core.constants.Constants.Instance.TICKS_TO_GIVE_UP;

import com.steadings.shared.domain.entities.PointEntity;
import java.util.Optional;
import java.util.UUID;

/**
 * A landmark's anchor that is an ordinary block of the world: what it is now, what its landmark
 * asks of it, and whether it is falling.
 */
public final class RealAnchorEntity {

    /** What the anchor is asked to be. */
    private final AnchorSettingsEntity settings;

    /** The block that is there now. */
    private String block;

    /** The falling entity it became, while it falls. */
    private Optional<UUID> falling;

    /**
     * The player who set it falling, if one did, until it has come down. Not saved, and only their
     * id is kept.
     */
    private Optional<UUID> feller = Optional.empty();

    /** The block state still to be checked once, after world generation is done with the spot. */
    private Optional<String> unplaced = Optional.empty();

    /** Where that entity was last seen. */
    private Optional<PointEntity> fallingAt;

    /** How many ticks it has been missing from a loaded place. */
    private int missing;

    /** An anchor that is an ordinary block, with where it is falling when it is. */
    public RealAnchorEntity(
            AnchorSettingsEntity settings,
            String block,
            Optional<UUID> falling,
            Optional<PointEntity> fallingAt) {
        this.settings = settings;
        this.block = block;
        this.falling = falling;
        this.fallingAt = fallingAt;
    }

    /** The block state to make sure of the first time the spot is loaded, such as after ores. */
    public Optional<String> unplaced() {
        return unplaced;
    }

    /** Remembers the block state that world generation was to put here. */
    public void toPlace(String state) {
        unplaced = Optional.of(state);
    }

    /** The spot has been made sure of; from now on a missing block means the anchor is gone. */
    public void placed() {
        unplaced = Optional.empty();
    }

    /** What its landmark asks of this anchor. */
    public AnchorSettingsEntity settings() {
        return settings;
    }

    /**
     * What is to be answered for by position: nothing while it is in the air, when nothing of it is
     * where it was.
     */
    public Optional<AnchorSettingsEntity> askedByPosition() {
        return falling.isEmpty() && settings.asksByPosition()
                ? Optional.of(settings)
                : Optional.empty();
    }

    /** The id of the block that stands there, or is falling. */
    public String block() {
        return block;
    }

    /** The falling block entity it currently is, if it is one. */
    public Optional<UUID> falling() {
        return falling;
    }

    /**
     * Where the falling entity was last known to be; absent in a world saved before this was kept.
     */
    public Optional<PointEntity> fallingAt() {
        return fallingAt;
    }

    /** The player who set the anchor falling, when that is known. */
    public Optional<UUID> feller() {
        return feller;
    }

    /** Records who took the anchor's support. */
    public void setOffBy(Optional<UUID> player) {
        feller = player;
    }

    /** Records that the block became another one that is still this anchor. */
    public void changeTo(String changed) {
        block = changed;
    }

    /** Starts following the anchor as a falling entity, and forgets who set it off before. */
    public void fall(UUID entity, PointEntity at) {
        falling = Optional.of(entity);
        feller = Optional.empty();
        fallingAt = Optional.of(at);
        missing = 0;
    }

    /** Records where the falling anchor is, so it is not counted as missing. */
    public void seenAt(PointEntity at) {
        fallingAt = Optional.of(at);
        missing = 0;
    }

    /**
     * Counts one more tick without the falling entity, starting over when {@code readable} is
     * false: it would not have been found where it was last. Returns whether to give it up.
     */
    public boolean missed(boolean readable) {
        missing = readable ? missing + 1 : 0;
        return missing >= TICKS_TO_GIVE_UP;
    }

    /** Ends the fall, once the anchor is a block again. */
    public void land() {
        falling = Optional.empty();
        feller = Optional.empty();
        fallingAt = Optional.empty();
        missing = 0;
    }
}
