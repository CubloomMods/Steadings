package com.steadings.features.landmark.domain;

import java.util.List;
import java.util.Optional;

/**
 * The outcome of reading one definition: the landmark unless something made it unusable, and every
 * message for the creator.
 */
public record ParsedLandmark(Optional<Landmark> landmark, List<String> problems) {
    public ParsedLandmark {
        problems = List.copyOf(problems);
    }
}
