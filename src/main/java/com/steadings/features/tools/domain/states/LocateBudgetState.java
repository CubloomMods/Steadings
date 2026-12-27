package com.steadings.features.tools.domain.states;

/** The time searches have used of the current server tick. */
public final class LocateBudgetState {
    /** The tick the time is counted for. */
    private int tick = -1;

    /** When the first step of that tick began, in nanoseconds. */
    private long began;

    /**
     * Whether another step may run in this tick. The first question of a tick starts its time, so
     * pass the moment before that tick's first step.
     */
    public boolean allows(int currentTick, long now, long budget) {
        if (currentTick != tick) {
            tick = currentTick;
            began = now;
        }
        return now - began < budget;
    }
}
