package com.steadings.instance;

import com.steadings.anchor.AnchorSettings;

import java.util.Optional;
import java.util.UUID;

/** A landmark's anchor that is an ordinary block of the world: what it is now, what its landmark asks of it, and whether it is falling. */
public final class RealAnchor {
    private final AnchorSettings settings;
    private String block;
    private UUID falling;

    public RealAnchor(AnchorSettings settings, String block, Optional<UUID> falling) {
        this.settings = settings;
        this.block = block;
        this.falling = falling.orElse(null);
    }

    public AnchorSettings settings() {
        return settings;
    }

    /** The id of the block that stands there, or is falling. */
    public String block() {
        return block;
    }

    /** The falling block entity it currently is, if it is one. */
    public Optional<UUID> falling() {
        return Optional.ofNullable(falling);
    }

    void changeTo(String changed) {
        block = changed;
    }

    void fall(UUID entity) {
        falling = entity;
    }

    void land() {
        falling = null;
    }
}
