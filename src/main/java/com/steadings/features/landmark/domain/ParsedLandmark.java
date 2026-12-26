package com.steadings.features.landmark.domain;

import com.steadings.core.errors.failures.Failure;
import java.util.List;
import java.util.Optional;

/**
 * The outcome of reading one definition: the landmark unless something made it unusable, and every
 * message for the creator.
 *
 * @param failure why there is no landmark, when something made the definition unusable
 */
public record ParsedLandmark(
        Optional<Landmark> landmark, List<String> problems, Optional<Failure> failure) {
    public ParsedLandmark {
        problems = List.copyOf(problems);
    }
}
