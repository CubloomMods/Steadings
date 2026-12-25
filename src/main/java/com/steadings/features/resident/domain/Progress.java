package com.steadings.features.resident.domain;

/**
 * Whether something that should be moving has stayed about where it was, judged once every few
 * ticks.
 */
public final class Progress {
    private final int window;
    private final double least;

    private int ticks;
    private boolean started;
    private double x;
    private double y;
    private double z;

    /**
     * @param window ticks between two judgements
     * @param least blocks it has to move in that time
     */
    public Progress(int window, double least) {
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
