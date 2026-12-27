package com.steadings.core.errors.failures;

/** A value that is missing, out of range, of the wrong form or contradicts another. */
public record InvalidFailure(String message) implements Failure {}
