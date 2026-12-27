package com.steadings.core.errors.failures;

/** Why something a creator wrote cannot be used. */
public sealed interface Failure permits InvalidFailure, UnreadableFailure {
    /** What the creator is told: the field and what it must be. */
    String message();
}
