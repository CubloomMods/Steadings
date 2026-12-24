package com.steadings.core.errors;

/** Why something a creator wrote cannot be used. */
public sealed interface Failure {
    /** What the creator is told: the field and what it must be. */
    String message();

    /** A value that is missing, out of range, of the wrong form or contradicts another. */
    record Invalid(String message) implements Failure {}

    /** Text or a file that cannot be read at all, such as broken JSON or SNBT. */
    record Unreadable(String message) implements Failure {}
}
