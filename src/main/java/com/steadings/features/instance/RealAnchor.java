package com.steadings.features.instance;

import static com.steadings.core.constants.InstanceConstants.TICKS_TO_GIVE_UP;

import com.steadings.features.anchor.domain.AnchorSettings;
import java.util.Optional;
import java.util.UUID;

/**
 * A landmark's anchor that is an ordinary block of the world: what it is now, what its landmark
 * asks of it, and whether it is falling.
 */
public final class RealAnchor {

    private final AnchorSettings settings;
    private String block;
    private UUID falling;

    /**
     * The player who set it falling, if one did, until it has come down. Not saved, and only their
     * id is kept.
     */
    private UUID feller;

    private Point fallingAt;
    private int missing;

    /** An anchor that is an ordinary block, with where it is falling when it is. */
    public RealAnchor(
            AnchorSettings settings,
            String block,
            Optional<UUID> falling,
            Optional<Point> fallingAt) {
        this.settings = settings;
        this.block = block;
        this.falling = falling.orElse(null);
        this.fallingAt = fallingAt.orElse(null);
    }

    /** What its landmark asks of this anchor. */
    public AnchorSettings settings() {
        return settings;
    }

    /**
     * What is to be answered for by position: nothing while it is in the air, when nothing of it is
     * where it was.
     */
    Optional<AnchorSettings> askedByPosition() {
        return falling == null && settings.asksByPosition()
                ? Optional.of(settings)
                : Optional.empty();
    }

    /** The id of the block that stands there, or is falling. */
    public String block() {
        return block;
    }

    /** The falling block entity it currently is, if it is one. */
    public Optional<UUID> falling() {
        return Optional.ofNullable(falling);
    }

    /**
     * Where the falling entity was last known to be; absent in a world saved before this was kept.
     */
    public Optional<Point> fallingAt() {
        return Optional.ofNullable(fallingAt);
    }

    /** The player who set the anchor falling, when that is known. */
    Optional<UUID> feller() {
        return Optional.ofNullable(feller);
    }

    /** Records who took the anchor's support. */
    void setOffBy(Optional<UUID> player) {
        feller = player.orElse(null);
    }

    /** Records that the block became another one that is still this anchor. */
    void changeTo(String changed) {
        block = changed;
    }

    /** Starts following the anchor as a falling entity, and forgets who set it off before. */
    void fall(UUID entity, Point at) {
        falling = entity;
        feller = null;
        fallingAt = at;
        missing = 0;
    }

    /** Records where the falling anchor is, so it is not counted as missing. */
    void seenAt(Point at) {
        fallingAt = at;
        missing = 0;
    }

    /**
     * One more tick without the falling entity.
     *
     * @param readable whether it would have been found where it was last, without which the count
     *     starts over
     * @return whether it has been missing long enough to be given up
     */
    boolean missed(boolean readable) {
        missing = readable ? missing + 1 : 0;
        return missing >= TICKS_TO_GIVE_UP;
    }

    /** Ends the fall, once the anchor is a block again. */
    void land() {
        falling = null;
        feller = null;
        fallingAt = null;
        missing = 0;
    }
}
