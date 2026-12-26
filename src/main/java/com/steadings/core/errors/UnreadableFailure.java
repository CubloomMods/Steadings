package com.steadings.core.errors;

/** Text or a file that cannot be read at all, such as broken JSON or SNBT. */
public record UnreadableFailure(String message) implements Failure {}
