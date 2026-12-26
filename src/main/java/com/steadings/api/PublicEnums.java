package com.steadings.api;

/** The enums other mods may use. */
public final class PublicEnums {
    /**
     * What Steadings knows about a landmark. Being unloaded changes nothing: the answer comes from
     * saved state.
     */
    public enum LandmarkStatus {
        /** Known, and its anchor has not been seen to be gone. */
        ACTIVE,
        /** Its anchor was removed. This never changes back; discard the target. */
        DESTROYED,
        /**
         * Never registered: not generated yet, not loaded since generating, or not a landmark. Says
         * nothing about destruction.
         */
        UNKNOWN
    }

    /** No instances: only static members. */
    private PublicEnums() {}
}
