package com.steadings.core.constants;

/** Whether a limit counts for each player on their own or for the landmark as a whole. */
public enum Scope {
    /** Counted for each player separately. */
    PLAYER,

    /** Counted once for the whole landmark. */
    LANDMARK
}
