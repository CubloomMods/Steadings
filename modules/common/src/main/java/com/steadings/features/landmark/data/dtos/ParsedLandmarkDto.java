package com.steadings.features.landmark.data.dtos;

import com.steadings.core.errors.failures.Failure;
import com.steadings.features.landmark.domain.entities.LandmarkEntity;
import java.util.List;
import java.util.Optional;

/**
 * The outcome of reading one definition: the landmark unless something made it unusable, and every
 * message for the creator.
 *
 * @param failure why there is no landmark, when something made the definition unusable
 */
public record ParsedLandmarkDto(
        Optional<LandmarkEntity> landmark, List<String> problems, Optional<Failure> failure) {
    public ParsedLandmarkDto {
        problems = List.copyOf(problems);
    }
}
