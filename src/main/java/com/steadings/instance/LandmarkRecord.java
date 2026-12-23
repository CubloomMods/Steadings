package com.steadings.instance;

import java.util.Optional;

/**
 * One generated landmark. Its type and start chunk identify it within a dimension, because Minecraft starts a structure at most once in
 * a chunk. Destruction is permanent.
 */
public final class LandmarkRecord {
    private final String type;
    private final long startChunk;
    private final Point position;
    private final Point anchor;
    private boolean destroyed;

    public LandmarkRecord(String type, long startChunk, Point position, Optional<Point> anchor, boolean destroyed) {
        this.type = type;
        this.startChunk = startChunk;
        this.position = position;
        this.anchor = anchor.orElse(null);
        this.destroyed = destroyed;
    }

    public String type() {
        return type;
    }

    public long startChunk() {
        return startChunk;
    }

    /** The anchor, or the middle of a landmark that has none. */
    public Point position() {
        return position;
    }

    public Optional<Point> anchor() {
        return Optional.ofNullable(anchor);
    }

    public boolean destroyed() {
        return destroyed;
    }

    void destroy() {
        destroyed = true;
    }
}
