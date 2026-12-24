package com.steadings.features.instance;

import com.steadings.features.anchor.domain.AnchorSettings;
import java.util.Optional;
import java.util.UUID;

/**
 * A landmark's anchor that is an ordinary block of the world: what it is now, what its landmark
 * asks of it, and whether it is falling.
 */
public final class RealAnchor {
    /**
     * How many ticks in a row a falling entity has to be missing from where it would be found
     * before it is given up.
     */
    static final int TICKS_TO_GIVE_UP = 20;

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

    Optional<UUID> feller() {
        return Optional.ofNullable(feller);
    }

    void setOffBy(Optional<UUID> player) {
        feller = player.orElse(null);
    }

    void changeTo(String changed) {
        block = changed;
    }

    void fall(UUID entity, Point at) {
        falling = entity;
        feller = null;
        fallingAt = at;
        missing = 0;
    }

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

    void land() {
        falling = null;
        feller = null;
        fallingAt = null;
        missing = 0;
    }
}
