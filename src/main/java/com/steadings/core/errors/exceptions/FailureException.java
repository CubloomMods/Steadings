package com.steadings.core.errors.exceptions;

import com.steadings.core.errors.failures.Failure;
import com.steadings.core.errors.failures.InvalidFailure;
import com.steadings.core.errors.failures.UnreadableFailure;

/**
 * Carries a failure out of the depth of a parser to the method that returns it as a result. It does
 * not leave the parsers.
 */
public final class FailureException extends IllegalArgumentException {
    /** The expected failure this stands for. */
    private final transient Failure failure;

    /** Keeps the failure's message as the exception's own, with what caused it. */
    private FailureException(Failure failure, Throwable cause) {
        super(failure.message(), cause);
        this.failure = failure;
    }

    /** Keeps the failure's message as the exception's own. */
    private FailureException(Failure failure) {
        super(failure.message());
        this.failure = failure;
    }

    /** A value that cannot be used. */
    public static FailureException invalid(String message) {
        return new FailureException(new InvalidFailure(message));
    }

    /** Text that cannot be read at all. */
    public static FailureException unreadable(String message, Throwable cause) {
        return new FailureException(new UnreadableFailure(message), cause);
    }

    /** The same kind of failure, told with where it happened in front. */
    public static FailureException within(String where, IllegalArgumentException cause) {
        String message = where + cause.getMessage();
        return new FailureException(
                of(cause) instanceof UnreadableFailure
                        ? new UnreadableFailure(message)
                        : new InvalidFailure(message),
                cause);
    }

    /**
     * The failure behind an exception; one the parsers did not raise counts as an invalid value.
     */
    public static Failure of(IllegalArgumentException exception) {
        return exception instanceof FailureException known
                ? known.failure
                : new InvalidFailure(exception.getMessage());
    }
}
