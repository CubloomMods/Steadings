package com.steadings.core.constants;

/** What happened to a landmark. */
public enum LandmarkEventKind {
    /** A player damaged a resident. Every damaging hit is its own event. */
    ATTACKED,
    /** A resident died, once for each entity that held the slot. */
    DIED,
    /** The landmark's anchor was removed, once for each landmark. */
    DESTROYED;

    /** Whether the event records a lasting change, which must be saved before anyone acts on it. */
    public boolean durable() {
        return this != ATTACKED;
    }
}
