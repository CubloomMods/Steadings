package com.steadings.core.constants;

/** Named values of the event code. */
public final class EventConstants {
    /**
     * How many reactions may follow one another before an event is dropped. Destruction is always
     * delivered.
     */
    public static final int MAX_DEPTH = 1;

    /** No instances: only static members. */
    private EventConstants() {}
}
