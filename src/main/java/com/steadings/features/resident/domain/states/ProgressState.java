package com.steadings.features.resident.domain.states;

/**
 * Whether something that should be moving has stayed about where it was, judged once every few
 * ticks.
 */
public final class ProgressState {
    /** Ticks between two judgements. */
    private final int window;

    /** The least blocks to move in that time. */
    private final double least;

    /** Ticks since the last judgement. */
    private int ticks;

    /** Whether a place to measure from has been taken. */
    private boolean started;

    /** Where the last judgement was, along x. */
    private double x;

    /** Where the last judgement was, along y. */
    private double y;

    /** Where the last judgement was, along z. */
    private double z;

    /** Judges every window ticks whether something moved at least the given blocks. */
    public ProgressState(int window, double least) {
        this.window = window;
        this.least = least;
    }

    /** Told the position each tick; true when the window just ended without enough movement. */
    public boolean stuck(double atX, double atY, double atZ) {
        if (started && ++ticks < window) return false;
        double moved = Math.hypot(Math.hypot(atX - x, atY - y), atZ - z);
        boolean stayed = started && moved < least;
        started = true;
        ticks = 0;
        x = atX;
        y = atY;
        z = atZ;
        return stayed;
    }

    /** Starts over, for a new destination. */
    public void reset() {
        started = false;
        ticks = 0;
    }
}
